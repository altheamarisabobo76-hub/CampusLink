package com.campuslink.service;

import com.campuslink.dto.ScheduleDtos;
import com.campuslink.entity.Enrollment;
import com.campuslink.entity.Instructor;
import com.campuslink.entity.Schedule;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.messaging.EventPublisher;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.ScheduleRepository;
import com.campuslink.repository.SubjectRepository;
import com.campuslink.repository.ClassroomRepository;
import com.campuslink.repository.InstructorRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final SubjectRepository subjectRepository;
    private final InstructorRepository instructorRepository;
    private final ClassroomRepository classroomRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;
    private final EventPublisher eventPublisher;

    public ScheduleService(ScheduleRepository scheduleRepository,
                           EnrollmentRepository enrollmentRepository,
                           SubjectRepository subjectRepository,
                           InstructorRepository instructorRepository,
                           ClassroomRepository classroomRepository,
                           CurrentUserService currentUserService,
                           ActivityLogService activityLogService,
                           EventPublisher eventPublisher) {
        this.scheduleRepository = scheduleRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.subjectRepository = subjectRepository;
        this.instructorRepository = instructorRepository;
        this.classroomRepository = classroomRepository;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<ScheduleDtos.ScheduleResponse> list(String q, Long instructorId, Long subjectId,
                                                    Long classroomId, String section,
                                                    String semester, String academicYear,
                                                    String day, String status) {
        Schedule.Day dayValue = parseDay(day);
        Schedule.Status statusValue = parseStatus(status);

        if (currentUserService.isStudent()) {
            Long studentId = currentUserService.requireCurrentStudent().getId();
            return scheduleRepository.findByStudentEnrollment(studentId, Enrollment.Status.ENROLLED)
                    .stream()
                    .filter(schedule -> matches(schedule, q, subjectId, classroomId, section,
                            semester, academicYear, dayValue, statusValue))
                    .map(this::toResponse)
                    .toList();
        }

        Long effectiveInstructorId = instructorId;
        if (currentUserService.isInstructor()) {
            effectiveInstructorId = currentUserService.requireCurrentInstructor().getId();
        }

        return scheduleRepository.search(blankToNull(q), effectiveInstructorId, subjectId, classroomId,
                        blankToNull(section), blankToNull(semester), blankToNull(academicYear),
                        dayValue, statusValue)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ScheduleDtos.ScheduleResponse> my() {
        if (currentUserService.isStudent()) {
            Long studentId = currentUserService.requireCurrentStudent().getId();
            return scheduleRepository.findByStudentEnrollment(studentId, Enrollment.Status.ENROLLED)
                    .stream().map(this::toResponse).toList();
        }
        if (currentUserService.isInstructor()) {
            Long instructorId = currentUserService.requireCurrentInstructor().getId();
            return scheduleRepository.search(null, instructorId, null, null, null, null, null, null, null)
                    .stream().map(this::toResponse).toList();
        }
        return scheduleRepository.search(null, null, null, null, null, null, null, null, null)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ScheduleDtos.ScheduleResponse> today() {
        Schedule.Day today = mapDay(LocalDate.now().getDayOfWeek());
        List<Schedule> schedules;
        if (currentUserService.isStudent()) {
            Long studentId = currentUserService.requireCurrentStudent().getId();
            schedules = scheduleRepository.findByStudentEnrollment(studentId, Enrollment.Status.ENROLLED)
                    .stream().filter(s -> s.getDayOfWeek() == today).toList();
        } else if (currentUserService.isInstructor()) {
            Long instructorId = currentUserService.requireCurrentInstructor().getId();
            schedules = scheduleRepository.search(null, instructorId, null, null, null, null, null, today, null);
        } else {
            schedules = scheduleRepository.findActive(Schedule.Status.ACTIVE, today);
        }
        return schedules.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ScheduleDtos.ScheduleResponse get(Long id) {
        Schedule schedule = findSchedule(id);
        assertCanAccess(schedule);
        return toResponse(schedule);
    }

    @Transactional
    public ScheduleDtos.ScheduleResponse create(ScheduleDtos.ScheduleRequest request) {
        validateTimes(request);
        validateNoConflict(null, request);

        Schedule schedule = new Schedule();
        applyFields(schedule, request);
        scheduleRepository.save(schedule);
        activityLogService.recordCurrent("SCHEDULE_CREATE", "Schedule", schedule.getId(),
                "Created schedule for " + schedule.getSubject().getSubjectCode()
                        + " (" + schedule.getSection() + ")");
        return toResponse(schedule);
    }

    @Transactional
    public ScheduleDtos.ScheduleResponse update(Long id, ScheduleDtos.ScheduleRequest request) {
        Schedule schedule = findSchedule(id);
        validateTimes(request);
        validateNoConflict(id, request);

        applyFields(schedule, request);
        scheduleRepository.save(schedule);
        activityLogService.recordCurrent("SCHEDULE_UPDATE", "Schedule", schedule.getId(),
                "Updated schedule for " + schedule.getSubject().getSubjectCode()
                        + " (" + schedule.getSection() + ")");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("scheduleId", schedule.getId());
        data.put("subjectCode", schedule.getSubject().getSubjectCode());
        data.put("subjectName", schedule.getSubject().getSubjectName());
        data.put("section", schedule.getSection());
        data.put("dayOfWeek", schedule.getDayOfWeek().name());
        data.put("startTime", schedule.getStartTime().toString());
        data.put("endTime", schedule.getEndTime().toString());
        data.put("roomName", schedule.getClassroom().getRoomName());
        data.put("updatedBy", currentUserService.requireCurrentUser().getFullName());
        eventPublisher.publish("schedule.updated", data);

        return toResponse(schedule);
    }

    @Transactional
    public void delete(Long id) {
        Schedule schedule = findSchedule(id);
        if (enrollmentRepository.countByScheduleId(id) > 0) {
            throw new BadRequestException("Cannot delete a schedule with enrolled students. "
                    + "Set the schedule to INACTIVE instead.");
        }
        scheduleRepository.delete(schedule);
        activityLogService.recordCurrent("SCHEDULE_DELETE", "Schedule", id,
                "Deleted schedule for " + schedule.getSubject().getSubjectCode());
    }

    @Transactional(readOnly = true)
    public List<ScheduleDtos.ScheduleStudentResponse> students(Long scheduleId) {
        Schedule schedule = findSchedule(scheduleId);
        assertCanAccess(schedule);
        if (currentUserService.isStudent()) {
            throw new AccessDeniedException("Students cannot view the class roster.");
        }
        return enrollmentRepository.findByScheduleIdDetailed(scheduleId)
                .stream().map(ScheduleDtos.ScheduleStudentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public Schedule findSchedule(Long id) {
        return scheduleRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found."));
    }

    @Transactional(readOnly = true)
    public void assertInstructorOwns(Schedule schedule) {
        if (currentUserService.isAcademicAdmin()) {
            return;
        }
        if (currentUserService.isInstructor()) {
            Long instructorId = currentUserService.requireCurrentInstructor().getId();
            if (!schedule.getInstructor().getId().equals(instructorId)) {
                throw new AccessDeniedException("You can only manage classes assigned to you.");
            }
            return;
        }
        throw new AccessDeniedException("You do not have permission to manage this class.");
    }

    private void assertCanAccess(Schedule schedule) {
        if (currentUserService.isAcademicAdmin()) {
            return;
        }
        if (currentUserService.isInstructor()) {
            Long instructorId = currentUserService.requireCurrentInstructor().getId();
            if (!schedule.getInstructor().getId().equals(instructorId)) {
                throw new AccessDeniedException("This class is not assigned to you.");
            }
            return;
        }
        if (currentUserService.isStudent()) {
            boolean enrolled = enrollmentRepository.existsByStudentUserIdAndScheduleId(
                    currentUserService.getUserId(), schedule.getId());
            if (!enrolled) {
                throw new AccessDeniedException("You are not enrolled in this class.");
            }
            return;
        }
        throw new AccessDeniedException("You do not have access to this class.");
    }

    private void applyFields(Schedule schedule, ScheduleDtos.ScheduleRequest request) {
        schedule.setSubject(subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new BadRequestException("Selected subject does not exist.")));
        Instructor instructor = instructorRepository.findById(request.instructorId())
                .orElseThrow(() -> new BadRequestException("Selected instructor does not exist."));
        schedule.setInstructor(instructor);
        schedule.setClassroom(classroomRepository.findById(request.classroomId())
                .orElseThrow(() -> new BadRequestException("Selected classroom does not exist.")));
        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setEndTime(request.endTime());
        schedule.setSection(request.section().trim());
        schedule.setSemester(request.semester().trim());
        schedule.setAcademicYear(request.academicYear().trim());
        schedule.setStatus(parseStatus(request.status()) == null ? Schedule.Status.ACTIVE
                : parseStatus(request.status()));
    }

    private void validateTimes(ScheduleDtos.ScheduleRequest request) {
        if (!request.startTime().isBefore(request.endTime())) {
            throw new BadRequestException("End time must be after start time.");
        }
    }

    private void validateNoConflict(Long excludeId, ScheduleDtos.ScheduleRequest request) {
        boolean conflict = scheduleRepository.existsConflict(excludeId, request.dayOfWeek(),
                request.startTime(), request.endTime(), request.instructorId(), request.classroomId());
        if (conflict) {
            throw new BadRequestException("Schedule conflict: the instructor or classroom is already "
                    + "booked during this time slot.");
        }
    }

    private ScheduleDtos.ScheduleResponse toResponse(Schedule schedule) {
        long enrolled = enrollmentRepository.countByScheduleIdAndStatus(schedule.getId(), Enrollment.Status.ENROLLED);
        return ScheduleDtos.ScheduleResponse.from(schedule, enrolled);
    }

    private boolean matches(Schedule schedule, String q, Long subjectId, Long classroomId,
                            String section, String semester, String academicYear,
                            Schedule.Day day, Schedule.Status status) {
        if (status != null && schedule.getStatus() != status) {
            return false;
        }
        if (day != null && schedule.getDayOfWeek() != day) {
            return false;
        }
        if (subjectId != null && !schedule.getSubject().getId().equals(subjectId)) {
            return false;
        }
        if (classroomId != null && !schedule.getClassroom().getId().equals(classroomId)) {
            return false;
        }
        if (section != null && !section.isBlank() && !schedule.getSection().equalsIgnoreCase(section.trim())) {
            return false;
        }
        if (semester != null && !semester.isBlank() && !schedule.getSemester().equalsIgnoreCase(semester.trim())) {
            return false;
        }
        if (academicYear != null && !academicYear.isBlank()
                && !schedule.getAcademicYear().equalsIgnoreCase(academicYear.trim())) {
            return false;
        }
        if (q != null && !q.isBlank()) {
            String needle = q.trim().toLowerCase();
            String haystack = (schedule.getSubject().getSubjectCode() + " "
                    + schedule.getSubject().getSubjectName() + " " + schedule.getSection()).toLowerCase();
            return haystack.contains(needle);
        }
        return true;
    }

    private Schedule.Day parseDay(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Schedule.Day.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid day of week.");
        }
    }

    private Schedule.Status parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Schedule.Status.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid schedule status.");
        }
    }

    private Schedule.Day mapDay(DayOfWeek dayOfWeek) {
        return Schedule.Day.valueOf(dayOfWeek.name());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
