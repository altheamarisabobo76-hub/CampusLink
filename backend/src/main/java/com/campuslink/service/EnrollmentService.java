package com.campuslink.service;

import com.campuslink.dto.EnrollmentDtos;
import com.campuslink.entity.Enrollment;
import com.campuslink.entity.Schedule;
import com.campuslink.entity.Student;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.exception.ScheduleConflictException;
import com.campuslink.messaging.EventPublisher;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.ScheduleRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class EnrollmentService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final ScheduleRepository scheduleRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;
    private final EventPublisher eventPublisher;
    private final ScheduleService scheduleService;
    private final EnrollmentConflictService conflictService;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             StudentRepository studentRepository,
                             ScheduleRepository scheduleRepository,
                             CurrentUserService currentUserService,
                             ActivityLogService activityLogService,
                             EventPublisher eventPublisher,
                             ScheduleService scheduleService,
                             EnrollmentConflictService conflictService) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.scheduleRepository = scheduleRepository;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
        this.eventPublisher = eventPublisher;
        this.scheduleService = scheduleService;
        this.conflictService = conflictService;
    }

    @Transactional(readOnly = true)
    public List<EnrollmentDtos.EnrollmentResponse> list(String q, Long scheduleId, Long studentId, String status) {
        Enrollment.Status statusValue = parseStatus(status);
        Long instructorId = currentUserService.isInstructor()
                ? currentUserService.requireCurrentInstructor().getId()
                : null;
        return enrollmentRepository.search(blankToNull(q), scheduleId, studentId, statusValue, instructorId)
                .stream().map(EnrollmentDtos.EnrollmentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<EnrollmentDtos.EnrollmentResponse> myEnrollments() {
        Student student = currentUserService.requireCurrentStudent();
        return enrollmentRepository.findByStudentIdDetailed(student.getId())
                .stream().map(EnrollmentDtos.EnrollmentResponse::from).toList();
    }

    @Transactional
    public EnrollmentDtos.EnrollmentResponse create(EnrollmentDtos.EnrollmentRequest request) {
        Student student = findStudent(request.studentId());
        Schedule schedule = scheduleService.findSchedule(request.scheduleId());
        assertActive(schedule);
        Enrollment.Status status = parseStatus(request.status()) == null
                ? Enrollment.Status.ENROLLED : parseStatus(request.status());

        try {
            validatePlacement(student, List.of(schedule), null, null, status);
        } catch (ScheduleConflictException ex) {
            conflictService.record(ex.getMessage());
            throw ex;
        }

        Enrollment enrollment = enrollmentRepository
                .findByStudentIdAndScheduleId(student.getId(), schedule.getId())
                .orElse(null);
        if (enrollment != null) {
            if (enrollment.getStatus() == Enrollment.Status.COMPLETED) {
                throw new BadRequestException("This student has already completed this class.");
            }
            enrollment.setStatus(status);
            enrollment.setEnrolledAt(LocalDateTime.now());
        } else {
            enrollment = new Enrollment();
            enrollment.setStudent(student);
            enrollment.setSchedule(schedule);
            enrollment.setStatus(status);
        }
        enrollmentRepository.save(enrollment);

        activityLogService.recordCurrent("ENROLLMENT_CREATE", "Enrollment", enrollment.getId(),
                "Enrolled " + student.getStudentNumber() + " in " + schedule.getSubject().getSubjectCode()
                        + " (" + schedule.getSection() + ")");

        Map<String, Object> data = baseEnrollmentEvent(student, schedule, enrollment.getId());
        data.put("status", enrollment.getStatus().name());
        eventPublisher.publish("enrollment.created", data);

        return EnrollmentDtos.EnrollmentResponse.from(enrollment);
    }

    /**
     * Confirms the enrollment wizard: every selected schedule is assigned to the
     * student in one transaction. Nothing is saved if any subject conflicts.
     */
    @Transactional
    public EnrollmentDtos.BulkEnrollmentResponse createBulk(EnrollmentDtos.BulkEnrollmentRequest request) {
        try {
            return doCreateBulk(request);
        } catch (ScheduleConflictException ex) {
            conflictService.record(ex.getMessage());
            throw ex;
        }
    }

    private EnrollmentDtos.BulkEnrollmentResponse doCreateBulk(EnrollmentDtos.BulkEnrollmentRequest request) {
        Student student = findStudent(request.studentId());

        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long scheduleId : request.scheduleIds()) {
            if (scheduleId != null) {
                uniqueIds.add(scheduleId);
            }
        }
        if (uniqueIds.isEmpty()) {
            throw new BadRequestException("Select at least one class schedule.");
        }

        List<Schedule> schedules = new ArrayList<>();
        for (Long scheduleId : uniqueIds) {
            Schedule schedule = scheduleService.findSchedule(scheduleId);
            assertActive(schedule);
            schedules.add(schedule);
        }
        Enrollment.Status status = parseStatus(request.status()) == null
                ? Enrollment.Status.ENROLLED : parseStatus(request.status());
        validatePlacement(student, schedules, null, null, status);

        schedules.sort((a, b) -> {
            int day = a.getDayOfWeek().compareTo(b.getDayOfWeek());
            return day != 0 ? day : a.getStartTime().compareTo(b.getStartTime());
        });

        List<EnrollmentDtos.EnrollmentResponse> saved = new ArrayList<>();
        int totalUnits = 0;
        StringBuilder codes = new StringBuilder();
        for (Schedule schedule : schedules) {
            Enrollment enrollment = enrollmentRepository
                    .findByStudentIdAndScheduleId(student.getId(), schedule.getId())
                    .orElse(null);
            if (enrollment != null) {
                if (enrollment.getStatus() == Enrollment.Status.COMPLETED) {
                    throw new ScheduleConflictException("This student has already completed "
                            + schedule.getSubject().getSubjectCode() + " (" + schedule.getSection() + ").");
                }
                enrollment.setStatus(Enrollment.Status.ENROLLED);
                enrollment.setEnrolledAt(LocalDateTime.now());
            } else {
                enrollment = new Enrollment();
                enrollment.setStudent(student);
                enrollment.setSchedule(schedule);
                enrollment.setStatus(Enrollment.Status.ENROLLED);
            }
            enrollmentRepository.save(enrollment);
            saved.add(EnrollmentDtos.EnrollmentResponse.from(enrollment));
            totalUnits += schedule.getSubject().getUnits();
            if (codes.length() > 0) {
                codes.append(", ");
            }
            codes.append(schedule.getSubject().getSubjectCode());
        }

        Schedule first = schedules.get(0);
        activityLogService.recordCurrent("ENROLLMENT_BULK_CREATE", "Enrollment", student.getId(),
                "Enrolled " + student.getStudentNumber() + " in " + schedules.size() + " subject(s) ["
                        + codes + "] for " + first.getAcademicYear() + " · " + first.getSemester());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("studentId", student.getId());
        data.put("studentUserId", student.getUser().getId());
        data.put("studentNumber", student.getStudentNumber());
        data.put("studentName", student.getUser().getFullName());
        data.put("count", saved.size());
        data.put("totalUnits", totalUnits);
        data.put("academicYear", first.getAcademicYear());
        data.put("semester", first.getSemester());
        data.put("subjectCodes", codes.toString());
        data.put("enrollmentIds", saved.stream().map(EnrollmentDtos.EnrollmentResponse::id).toList());
        eventPublisher.publish("enrollment.bulk-created", data);

        return new EnrollmentDtos.BulkEnrollmentResponse(
                student.getId(),
                student.getStudentNumber(),
                student.getUser().getFullName(),
                saved.size(),
                totalUnits,
                first.getAcademicYear(),
                first.getSemester(),
                saved
        );
    }

    @Transactional
    public EnrollmentDtos.EnrollmentResponse update(Long id, EnrollmentDtos.EnrollmentRequest request) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found."));
        Student oldStudent = enrollment.getStudent();
        Schedule oldSchedule = enrollment.getSchedule();
        Student newStudent = findStudent(request.studentId());
        Schedule newSchedule = scheduleService.findSchedule(request.scheduleId());
        Enrollment.Status newStatus = parseStatus(request.status());
        Enrollment.Status resultingStatus = newStatus == null ? enrollment.getStatus() : newStatus;

        boolean reassigned = !oldStudent.getId().equals(newStudent.getId())
                || !oldSchedule.getId().equals(newSchedule.getId());
        boolean reactivating = resultingStatus == Enrollment.Status.ENROLLED
                && enrollment.getStatus() != Enrollment.Status.ENROLLED;
        if (resultingStatus == Enrollment.Status.ENROLLED && (reassigned || reactivating)) {
            try {
                Long currentScheduleId = oldStudent.getId().equals(newStudent.getId())
                        ? oldSchedule.getId() : null;
                validatePlacement(newStudent, List.of(newSchedule), enrollment.getId(),
                        currentScheduleId, Enrollment.Status.ENROLLED);
            } catch (ScheduleConflictException ex) {
                conflictService.record(ex.getMessage());
                throw ex;
            }
        }

        enrollment.setStudent(newStudent);
        enrollment.setSchedule(newSchedule);
        if (newStatus != null) {
            enrollment.setStatus(newStatus);
        }
        enrollmentRepository.save(enrollment);

        activityLogService.recordCurrent("ENROLLMENT_UPDATE", "Enrollment", enrollment.getId(),
                "Updated " + newStudent.getStudentNumber() + " — " + oldSchedule.getSubject().getSubjectCode()
                        + " (" + oldSchedule.getSection() + ") to " + newSchedule.getSubject().getSubjectCode()
                        + " (" + newSchedule.getSection() + "), status " + enrollment.getStatus().name());

        if (!oldStudent.getId().equals(newStudent.getId())) {
            Map<String, Object> removed = removalEvent(oldStudent, oldSchedule, enrollment.getId());
            eventPublisher.publish("enrollment.removed", removed);
        }
        Map<String, Object> data = baseEnrollmentEvent(newStudent, newSchedule, enrollment.getId());
        data.put("status", enrollment.getStatus().name());
        eventPublisher.publish("enrollment.updated", data);

        return EnrollmentDtos.EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public void delete(Long id) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found."));
        Student student = enrollment.getStudent();
        Schedule schedule = enrollment.getSchedule();
        enrollmentRepository.delete(enrollment);
        activityLogService.recordCurrent("ENROLLMENT_DELETE", "Enrollment", id,
                "Removed enrollment for " + student.getStudentNumber() + " in "
                        + schedule.getSubject().getSubjectCode() + " (" + schedule.getSection() + ")");
        eventPublisher.publish("enrollment.removed", removalEvent(student, schedule, id));
    }

    // ---------------------------------------------------------------------
    // Validation helpers
    // ---------------------------------------------------------------------

    private void validatePlacement(Student student, List<Schedule> targets, Long excludeEnrollmentId,
                                   Long currentScheduleId, Enrollment.Status status) {
        if (status != Enrollment.Status.ENROLLED) {
            return;
        }
        Schedule first = targets.get(0);
        for (Schedule schedule : targets) {
            if (!sameTerm(first, schedule)) {
                throw new BadRequestException("All selected subjects must belong to the same academic year "
                        + "and semester.");
            }
        }

        Set<Long> subjectIds = new LinkedHashSet<>();
        for (Schedule schedule : targets) {
            if (!subjectIds.add(schedule.getSubject().getId())) {
                throw new ScheduleConflictException("Only one class section can be selected per subject: "
                        + schedule.getSubject().getSubjectCode() + ".");
            }
        }
        for (int i = 0; i < targets.size(); i++) {
            for (int j = i + 1; j < targets.size(); j++) {
                if (overlaps(targets.get(i), targets.get(j))) {
                    throw new ScheduleConflictException(overlapMessage(targets.get(i), targets.get(j)));
                }
            }
        }

        List<Enrollment> existing = enrollmentRepository.findByStudentIdDetailed(student.getId());
        for (Enrollment other : existing) {
            if (other.getStatus() != Enrollment.Status.ENROLLED
                    || (excludeEnrollmentId != null && excludeEnrollmentId.equals(other.getId()))
                    || !sameTerm(first, other.getSchedule())) {
                continue;
            }
            for (Schedule target : targets) {
                if (target.getId().equals(other.getSchedule().getId())) {
                    throw new ScheduleConflictException(student.getStudentNumber()
                            + " is already enrolled in " + target.getSubject().getSubjectCode()
                            + " (" + target.getSection() + ") for this term.");
                }
                if (target.getSubject().getId().equals(other.getSchedule().getSubject().getId())) {
                    throw new ScheduleConflictException("Duplicate subject: " + student.getStudentNumber()
                            + " is already enrolled in " + target.getSubject().getSubjectCode()
                            + " (" + other.getSchedule().getSection() + ") for this term.");
                }
                if (overlaps(target, other.getSchedule())) {
                    throw new ScheduleConflictException(overlapMessage(target, other.getSchedule()));
                }
            }
        }

        for (Schedule schedule : targets) {
            int capacity = schedule.getClassroom().getCapacity() == null
                    ? 0 : schedule.getClassroom().getCapacity();
            long enrolled = enrollmentRepository.countByScheduleIdAndStatus(
                    schedule.getId(), Enrollment.Status.ENROLLED);
            if (excludeEnrollmentId != null && schedule.getId().equals(currentScheduleId)) {
                enrolled = Math.max(0, enrolled - 1);
            }
            if (enrolled >= capacity) {
                throw new BadRequestException(schedule.getSubject().getSubjectCode() + " ("
                        + schedule.getSection() + ") is full. Classroom " + schedule.getClassroom().getRoomCode()
                        + " has reached its capacity of " + capacity + ".");
            }
            List<Schedule> clashes = scheduleRepository.findOverlapping(schedule.getId(),
                    schedule.getDayOfWeek(), schedule.getStartTime(), schedule.getEndTime(),
                    schedule.getInstructor().getId(), schedule.getClassroom().getId());
            for (Schedule clash : clashes) {
                if (!sameTerm(schedule, clash) || containsSchedule(targets, clash.getId())) {
                    continue;
                }
                if (clash.getInstructor().getId().equals(schedule.getInstructor().getId())) {
                    throw new ScheduleConflictException("Instructor conflict: "
                            + schedule.getInstructor().getUser().getFullName() + " is already booked for "
                            + clash.getSubject().getSubjectCode() + " (" + clash.getSection() + ") on "
                            + prettyDay(clash) + " " + time(clash.getStartTime()) + "–"
                            + time(clash.getEndTime()) + ".");
                }
                throw new ScheduleConflictException("Classroom conflict: "
                        + schedule.getClassroom().getRoomCode() + " is already booked for "
                        + clash.getSubject().getSubjectCode() + " (" + clash.getSection() + ") on "
                        + prettyDay(clash) + " " + time(clash.getStartTime()) + "–"
                        + time(clash.getEndTime()) + ".");
            }
        }
    }

    private boolean containsSchedule(List<Schedule> schedules, Long id) {
        return schedules.stream().anyMatch(schedule -> schedule.getId().equals(id));
    }

    private boolean sameTerm(Schedule first, Schedule second) {
        return first.getAcademicYear().equalsIgnoreCase(second.getAcademicYear())
                && first.getSemester().equalsIgnoreCase(second.getSemester());
    }

    private boolean overlaps(Schedule first, Schedule second) {
        return first.getDayOfWeek() == second.getDayOfWeek()
                && first.getStartTime().isBefore(second.getEndTime())
                && second.getStartTime().isBefore(first.getEndTime());
    }

    private String overlapMessage(Schedule first, Schedule second) {
        return "Schedule conflict: " + first.getSubject().getSubjectCode() + " (" + first.getSection()
                + ", " + prettyDay(first) + " " + time(first.getStartTime()) + "–"
                + time(first.getEndTime()) + ") overlaps with " + second.getSubject().getSubjectCode()
                + " (" + second.getSection() + ", " + prettyDay(second) + " "
                + time(second.getStartTime()) + "–" + time(second.getEndTime()) + ").";
    }

    private String prettyDay(Schedule schedule) {
        String value = schedule.getDayOfWeek().name().toLowerCase();
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private String time(java.time.LocalTime value) {
        return value.format(TIME_FORMAT);
    }

    private void assertActive(Schedule schedule) {
        if (schedule.getStatus() != Schedule.Status.ACTIVE) {
            throw new BadRequestException("The class schedule for " + schedule.getSubject().getSubjectCode()
                    + " (" + schedule.getSection() + ") is no longer active.");
        }
    }

    private Student findStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
    }

    private Map<String, Object> baseEnrollmentEvent(Student student, Schedule schedule, Long enrollmentId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("enrollmentId", enrollmentId);
        data.put("studentId", student.getId());
        data.put("studentUserId", student.getUser().getId());
        data.put("studentNumber", student.getStudentNumber());
        data.put("subjectCode", schedule.getSubject().getSubjectCode());
        data.put("subjectName", schedule.getSubject().getSubjectName());
        data.put("section", schedule.getSection());
        data.put("dayOfWeek", schedule.getDayOfWeek().name());
        data.put("startTime", time(schedule.getStartTime()));
        data.put("endTime", time(schedule.getEndTime()));
        data.put("roomName", schedule.getClassroom().getRoomName());
        data.put("instructorName", schedule.getInstructor().getUser().getFullName());
        data.put("semester", schedule.getSemester());
        data.put("academicYear", schedule.getAcademicYear());
        return data;
    }

    private Map<String, Object> removalEvent(Student student, Schedule schedule, Long enrollmentId) {
        Map<String, Object> data = baseEnrollmentEvent(student, schedule, enrollmentId);
        data.put("status", "REMOVED");
        return data;
    }

    private Enrollment.Status parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enrollment.Status.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid enrollment status.");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
