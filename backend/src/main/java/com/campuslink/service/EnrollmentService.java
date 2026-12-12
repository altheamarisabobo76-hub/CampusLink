package com.campuslink.service;

import com.campuslink.dto.EnrollmentDtos;
import com.campuslink.entity.Enrollment;
import com.campuslink.entity.Schedule;
import com.campuslink.entity.Student;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.messaging.EventPublisher;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.ScheduleRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final ScheduleRepository scheduleRepository;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;
    private final EventPublisher eventPublisher;
    private final ScheduleService scheduleService;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             StudentRepository studentRepository,
                             ScheduleRepository scheduleRepository,
                             CurrentUserService currentUserService,
                             ActivityLogService activityLogService,
                             EventPublisher eventPublisher,
                             ScheduleService scheduleService) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.scheduleRepository = scheduleRepository;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
        this.eventPublisher = eventPublisher;
        this.scheduleService = scheduleService;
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
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        Schedule schedule = scheduleService.findSchedule(request.scheduleId());

        if (enrollmentRepository.existsByStudentIdAndScheduleId(student.getId(), schedule.getId())) {
            throw new BadRequestException("The student is already enrolled in this class.");
        }
        long currentEnrolled = enrollmentRepository.countByScheduleIdAndStatus(
                schedule.getId(), Enrollment.Status.ENROLLED);
        if (currentEnrolled >= schedule.getClassroom().getCapacity()) {
            throw new BadRequestException("The classroom capacity for this class has been reached.");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setStudent(student);
        enrollment.setSchedule(schedule);
        enrollment.setStatus(parseStatus(request.status()) == null
                ? Enrollment.Status.ENROLLED : parseStatus(request.status()));
        enrollmentRepository.save(enrollment);

        activityLogService.recordCurrent("ENROLLMENT_CREATE", "Enrollment", enrollment.getId(),
                "Enrolled " + student.getStudentNumber() + " in " + schedule.getSubject().getSubjectCode()
                        + " (" + schedule.getSection() + ")");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("enrollmentId", enrollment.getId());
        data.put("studentId", student.getId());
        data.put("studentUserId", student.getUser().getId());
        data.put("subjectCode", schedule.getSubject().getSubjectCode());
        data.put("subjectName", schedule.getSubject().getSubjectName());
        data.put("section", schedule.getSection());
        data.put("semester", schedule.getSemester());
        data.put("academicYear", schedule.getAcademicYear());
        data.put("status", enrollment.getStatus().name());
        eventPublisher.publish("enrollment.created", data);

        return EnrollmentDtos.EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public EnrollmentDtos.EnrollmentResponse update(Long id, EnrollmentDtos.EnrollmentRequest request) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found."));
        Enrollment.Status status = parseStatus(request.status());
        if (status != null) {
            enrollment.setStatus(status);
        }
        enrollmentRepository.save(enrollment);
        activityLogService.recordCurrent("ENROLLMENT_UPDATE", "Enrollment", enrollment.getId(),
                "Updated enrollment status to " + enrollment.getStatus().name());
        return EnrollmentDtos.EnrollmentResponse.from(enrollment);
    }

    @Transactional
    public void delete(Long id) {
        Enrollment enrollment = enrollmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment not found."));
        enrollmentRepository.delete(enrollment);
        activityLogService.recordCurrent("ENROLLMENT_DELETE", "Enrollment", id,
                "Removed enrollment for " + enrollment.getStudent().getStudentNumber());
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
