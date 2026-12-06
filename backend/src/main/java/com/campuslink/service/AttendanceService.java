package com.campuslink.service;

import com.campuslink.dto.AttendanceDtos;
import com.campuslink.entity.Attendance;
import com.campuslink.entity.Enrollment;
import com.campuslink.entity.Schedule;
import com.campuslink.entity.Student;
import com.campuslink.entity.User;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.messaging.EventPublisher;
import com.campuslink.repository.AttendanceRepository;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final ScheduleService scheduleService;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;
    private final EventPublisher eventPublisher;

    public AttendanceService(AttendanceRepository attendanceRepository,
                             EnrollmentRepository enrollmentRepository,
                             StudentRepository studentRepository,
                             ScheduleService scheduleService,
                             CurrentUserService currentUserService,
                             ActivityLogService activityLogService,
                             EventPublisher eventPublisher) {
        this.attendanceRepository = attendanceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.scheduleService = scheduleService;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<AttendanceDtos.AttendanceResponse> list(Long scheduleId, Long studentId,
                                                        LocalDate from, LocalDate to, String status) {
        Long effectiveStudentId = studentId;
        Long instructorId = null;
        if (currentUserService.isStudent()) {
            effectiveStudentId = currentUserService.requireCurrentStudent().getId();
        } else if (currentUserService.isInstructor()) {
            instructorId = currentUserService.requireCurrentInstructor().getId();
        }
        Attendance.Status statusValue = parseStatus(status);
        return attendanceRepository.search(scheduleId, effectiveStudentId, instructorId, from, to, statusValue)
                .stream().map(AttendanceDtos.AttendanceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceDtos.AttendanceResponse> myAttendance() {
        Long studentId = currentUserService.requireCurrentStudent().getId();
        return attendanceRepository.search(null, studentId, null, null, null, null)
                .stream().map(AttendanceDtos.AttendanceResponse::from).toList();
    }

    @Transactional
    public AttendanceDtos.AttendanceResponse record(AttendanceDtos.AttendanceRequest request) {
        Schedule schedule = scheduleService.findSchedule(request.scheduleId());
        scheduleService.assertInstructorOwns(schedule);
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        if (!enrollmentRepository.existsByStudentIdAndScheduleId(student.getId(), schedule.getId())) {
            throw new BadRequestException("The student is not enrolled in this class.");
        }
        if (attendanceRepository.findByScheduleIdAndStudentIdAndAttendanceDate(
                schedule.getId(), student.getId(), request.attendanceDate()).isPresent()) {
            throw new BadRequestException("Attendance has already been recorded for this student and date. "
                    + "Use the update action instead.");
        }

        Attendance attendance = new Attendance();
        attendance.setSchedule(schedule);
        attendance.setStudent(student);
        attendance.setAttendanceDate(request.attendanceDate());
        attendance.setStatus(request.status());
        attendance.setRemarks(request.remarks());
        attendance.setRecordedBy(currentUserService.requireCurrentUser());
        attendanceRepository.save(attendance);

        activityLogService.recordCurrent("ATTENDANCE_CREATE", "Attendance", attendance.getId(),
                "Recorded " + attendance.getStatus().name() + " for "
                        + student.getStudentNumber() + " on " + attendance.getAttendanceDate());
        publishAttendanceEvent("attendance.submitted", attendance, null);
        return AttendanceDtos.AttendanceResponse.from(attendance);
    }

    @Transactional
    public List<AttendanceDtos.AttendanceResponse> bulkRecord(AttendanceDtos.BulkAttendanceRequest request) {
        Schedule schedule = scheduleService.findSchedule(request.scheduleId());
        scheduleService.assertInstructorOwns(schedule);

        Set<Long> enrolledStudentIds = new LinkedHashSet<>();
        for (Enrollment enrollment : enrollmentRepository.findByScheduleIdDetailed(schedule.getId())) {
            enrolledStudentIds.add(enrollment.getStudent().getId());
        }

        List<Attendance> saved = new ArrayList<>();
        for (AttendanceDtos.StudentMark mark : request.records()) {
            if (!enrolledStudentIds.contains(mark.studentId())) {
                throw new BadRequestException("Student id " + mark.studentId()
                        + " is not enrolled in the selected class.");
            }
            Student student = studentRepository.findById(mark.studentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
            Attendance attendance = attendanceRepository
                    .findByScheduleIdAndStudentIdAndAttendanceDate(
                            schedule.getId(), student.getId(), request.attendanceDate())
                    .orElseGet(Attendance::new);
            boolean isNew = attendance.getId() == null;
            attendance.setSchedule(schedule);
            attendance.setStudent(student);
            attendance.setAttendanceDate(request.attendanceDate());
            attendance.setStatus(mark.status());
            attendance.setRemarks(mark.remarks());
            attendance.setRecordedBy(currentUserService.requireCurrentUser());
            attendanceRepository.save(attendance);
            saved.add(attendance);
            publishAttendanceEvent(isNew ? "attendance.submitted" : "attendance.updated", attendance, null);
        }

        activityLogService.recordCurrent("ATTENDANCE_BULK", "Schedule", schedule.getId(),
                "Recorded attendance for " + saved.size() + " students on " + request.attendanceDate()
                        + " in " + schedule.getSubject().getSubjectCode());
        return saved.stream().map(AttendanceDtos.AttendanceResponse::from).toList();
    }

    @Transactional
    public AttendanceDtos.AttendanceResponse update(Long id, AttendanceDtos.AttendanceUpdateRequest request) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found."));
        scheduleService.assertInstructorOwns(attendance.getSchedule());

        Attendance.Status previous = attendance.getStatus();
        attendance.setStatus(request.status());
        attendance.setRemarks(request.remarks());
        attendance.setRecordedBy(currentUserService.requireCurrentUser());
        attendanceRepository.save(attendance);

        activityLogService.recordCurrent("ATTENDANCE_UPDATE", "Attendance", attendance.getId(),
                "Changed attendance from " + previous.name() + " to " + attendance.getStatus().name());
        publishAttendanceEvent("attendance.updated", attendance,
                Map.of("previousStatus", previous.name(), "reason", request.remarks() == null ? "" : request.remarks()));
        return AttendanceDtos.AttendanceResponse.from(attendance);
    }

    @Transactional
    public void delete(Long id) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance record not found."));
        scheduleService.assertInstructorOwns(attendance.getSchedule());
        String studentNumber = attendance.getStudent().getStudentNumber();
        LocalDate date = attendance.getAttendanceDate();
        attendanceRepository.delete(attendance);
        activityLogService.recordCurrent("ATTENDANCE_DELETE", "Attendance", id,
                "Deleted attendance record for " + studentNumber + " on " + date);
    }

    @Transactional(readOnly = true)
    public AttendanceDtos.AttendanceSummaryResponse summary(LocalDate from, LocalDate to, Long scheduleId) {
        Long studentId = null;
        Long instructorId = null;
        if (currentUserService.isStudent()) {
            studentId = currentUserService.requireCurrentStudent().getId();
        } else if (currentUserService.isInstructor()) {
            instructorId = currentUserService.requireCurrentInstructor().getId();
        }

        List<Object[]> rows = attendanceRepository.summaryRows(from, to, scheduleId, studentId, instructorId);
        Map<Long, SummaryAccumulator> accumulator = new LinkedHashMap<>();
        for (Object[] row : rows) {
            Long id = ((Number) row[0]).longValue();
            SummaryAccumulator acc = accumulator.computeIfAbsent(id, key ->
                    new SummaryAccumulator(id, (String) row[1], (String) row[2]));
            Attendance.Status status = (Attendance.Status) row[3];
            long count = ((Number) row[4]).longValue();
            acc.add(status, count);
        }

        List<AttendanceDtos.AttendanceSummary> summaries = accumulator.values().stream()
                .map(SummaryAccumulator::toSummary)
                .sorted(Comparator.comparing(AttendanceDtos.AttendanceSummary::studentName))
                .toList();
        long total = summaries.stream().mapToLong(AttendanceDtos.AttendanceSummary::totalRecords).sum();
        long attended = summaries.stream().mapToLong(s -> s.present() + s.late()).sum();
        double rate = total == 0 ? 0.0 : round(attended * 100.0 / total);
        return new AttendanceDtos.AttendanceSummaryResponse(summaries, total, rate);
    }

    @Transactional(readOnly = true)
    public AttendanceDtos.AttendanceSummaryResponse studentSummary(Long studentId) {
        return summary(null, null, null);
    }

    private void publishAttendanceEvent(String type, Attendance attendance, Map<String, Object> extra) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("attendanceId", attendance.getId());
        data.put("studentId", attendance.getStudent().getId());
        data.put("studentUserId", attendance.getStudent().getUser().getId());
        data.put("studentName", attendance.getStudent().getUser().getFullName());
        data.put("subjectCode", attendance.getSchedule().getSubject().getSubjectCode());
        data.put("subjectName", attendance.getSchedule().getSubject().getSubjectName());
        data.put("date", attendance.getAttendanceDate().toString());
        data.put("status", attendance.getStatus().name());
        data.put("recordedBy", attendance.getRecordedBy() != null
                ? attendance.getRecordedBy().getFullName() : "System");
        if (extra != null) {
            data.putAll(extra);
        }
        eventPublisher.publish(type, data);
    }

    private Attendance.Status parseStatus(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Attendance.Status.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid attendance status.");
        }
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private static final class SummaryAccumulator {
        private final Long studentId;
        private final String studentNumber;
        private final String studentName;
        private long present;
        private long absent;
        private long late;
        private long excused;

        private SummaryAccumulator(Long studentId, String studentNumber, String studentName) {
            this.studentId = studentId;
            this.studentNumber = studentNumber;
            this.studentName = studentName;
        }

        private void add(Attendance.Status status, long count) {
            switch (status) {
                case PRESENT -> present += count;
                case ABSENT -> absent += count;
                case LATE -> late += count;
                case EXCUSED -> excused += count;
            }
        }

        private AttendanceDtos.AttendanceSummary toSummary() {
            long total = present + absent + late + excused;
            double rate = total == 0 ? 0.0
                    : BigDecimal.valueOf((present + late) * 100.0 / total)
                    .setScale(1, RoundingMode.HALF_UP).doubleValue();
            return new AttendanceDtos.AttendanceSummary(studentId, studentNumber, studentName,
                    total, present, absent, late, excused, rate);
        }
    }
}
