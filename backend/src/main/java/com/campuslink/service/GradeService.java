package com.campuslink.service;

import com.campuslink.dto.GradeDtos;
import com.campuslink.entity.Enrollment;
import com.campuslink.entity.Grade;
import com.campuslink.entity.Schedule;
import com.campuslink.entity.Student;
import com.campuslink.exception.BadRequestException;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.messaging.EventPublisher;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.GradeRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class GradeService {

    private final GradeRepository gradeRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final ScheduleService scheduleService;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;
    private final EventPublisher eventPublisher;

    public GradeService(GradeRepository gradeRepository,
                        EnrollmentRepository enrollmentRepository,
                        StudentRepository studentRepository,
                        ScheduleService scheduleService,
                        CurrentUserService currentUserService,
                        ActivityLogService activityLogService,
                        EventPublisher eventPublisher) {
        this.gradeRepository = gradeRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.scheduleService = scheduleService;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<GradeDtos.GradeResponse> list(Long studentId, Long scheduleId, Long subjectId,
                                              String semester, String academicYear, String remarks) {
        Long effectiveStudentId = studentId;
        Long instructorId = null;
        if (currentUserService.isStudent()) {
            effectiveStudentId = currentUserService.requireCurrentStudent().getId();
        } else if (currentUserService.isInstructor()) {
            instructorId = currentUserService.requireCurrentInstructor().getId();
        }
        Grade.Remarks remarksValue = parseRemarks(remarks);
        return gradeRepository.search(effectiveStudentId, scheduleId, subjectId, instructorId,
                        blankToNull(semester), blankToNull(academicYear), remarksValue)
                .stream().map(GradeDtos.GradeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<GradeDtos.GradeResponse> myGrades() {
        Long studentId = currentUserService.requireCurrentStudent().getId();
        return gradeRepository.search(studentId, null, null, null, null, null, null)
                .stream().map(GradeDtos.GradeResponse::from).toList();
    }

    @Transactional
    public GradeDtos.GradeResponse create(GradeDtos.GradeRequest request) {
        Schedule schedule = scheduleService.findSchedule(request.scheduleId());
        scheduleService.assertInstructorOwns(schedule);
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));

        if (!enrollmentRepository.existsByStudentIdAndScheduleId(student.getId(), schedule.getId())) {
            throw new BadRequestException("The student is not enrolled in this class.");
        }
        if (gradeRepository.existsByScheduleIdAndStudentIdAndTermAndAcademicYearAndSemester(
                schedule.getId(), student.getId(), request.term(), request.academicYear(), request.semester())) {
            throw new BadRequestException("A grade record already exists for this student and term. "
                    + "Use the update action instead.");
        }

        Grade grade = new Grade();
        grade.setSchedule(schedule);
        grade.setStudent(student);
        grade.setTerm(request.term());
        grade.setAcademicYear(request.academicYear());
        grade.setSemester(request.semester());
        applyGradeValues(grade, request);
        grade.setSubmittedBy(currentUserService.requireCurrentUser());
        gradeRepository.save(grade);
        syncEnrollmentStatus(grade);

        activityLogService.recordCurrent("GRADE_CREATE", "Grade", grade.getId(),
                "Posted grade " + Grade.label(grade.getRemarks(), grade.getFinalRating())
                        + " for " + student.getStudentNumber()
                        + " in " + schedule.getSubject().getSubjectCode());
        publishGradeEvent("grade.posted", grade, schedule, student, null);
        return GradeDtos.GradeResponse.from(grade);
    }

    @Transactional
    public GradeDtos.GradeResponse update(Long id, GradeDtos.GradeRequest request) {
        Grade grade = gradeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grade record not found."));
        Schedule schedule = grade.getSchedule();
        scheduleService.assertInstructorOwns(schedule);

        if (!grade.getStudent().getId().equals(request.studentId())
                || !schedule.getId().equals(request.scheduleId())) {
            throw new BadRequestException("The student and schedule of an existing grade cannot be changed. "
                    + "Delete the record and create a new one.");
        }
        if (!grade.getTerm().equalsIgnoreCase(request.term())
                || !grade.getAcademicYear().equalsIgnoreCase(request.academicYear())
                || !grade.getSemester().equalsIgnoreCase(request.semester())) {
            if (gradeRepository.existsByScheduleIdAndStudentIdAndTermAndAcademicYearAndSemester(
                    schedule.getId(), grade.getStudent().getId(), request.term(),
                    request.academicYear(), request.semester())) {
                throw new BadRequestException("A grade record already exists for the requested term.");
            }
        }

        BigDecimal previousGrade = grade.getFinalRating();
        String previousLabel = Grade.label(grade.getRemarks(), grade.getFinalRating());
        grade.setTerm(request.term());
        grade.setAcademicYear(request.academicYear());
        grade.setSemester(request.semester());
        applyGradeValues(grade, request);
        grade.setSubmittedBy(currentUserService.requireCurrentUser());
        gradeRepository.save(grade);
        syncEnrollmentStatus(grade);

        activityLogService.recordCurrent("GRADE_UPDATE", "Grade", grade.getId(),
                "Updated grade from " + previousLabel + " to "
                        + Grade.label(grade.getRemarks(), grade.getFinalRating())
                        + " for " + grade.getStudent().getStudentNumber());
        publishGradeEvent("grade.updated", grade, schedule, grade.getStudent(), previousGrade);
        return GradeDtos.GradeResponse.from(grade);
    }

    @Transactional
    public void delete(Long id) {
        Grade grade = gradeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grade record not found."));
        if (grade.getRemarks() == Grade.Remarks.DROPPED) {
            enrollmentRepository.findByStudentIdAndScheduleId(
                            grade.getStudent().getId(), grade.getSchedule().getId())
                    .ifPresent(enrollment -> enrollment.setStatus(Enrollment.Status.ENROLLED));
        }
        gradeRepository.delete(grade);
        activityLogService.recordCurrent("GRADE_DELETE", "Grade", id,
                "Deleted grade record for " + grade.getStudent().getStudentNumber());
    }

    @Transactional(readOnly = true)
    public BigDecimal averageForStudent(Long studentId) {
        Double average = gradeRepository.averageRatingByStudent(studentId);
        if (average == null) {
            return null;
        }
        return BigDecimal.valueOf(average).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public List<GradeDtos.GradeSummaryRow> summaryByStudent() {
        List<Grade> grades = gradeRepository.search(null, null, null, null, null, null, null);
        Map<Long, SummaryAccumulator> accumulator = new LinkedHashMap<>();
        for (Grade grade : grades) {
            SummaryAccumulator acc = accumulator.computeIfAbsent(grade.getStudent().getId(), key ->
                    new SummaryAccumulator(grade.getStudent().getId(),
                            grade.getStudent().getStudentNumber(),
                            grade.getStudent().getUser().getFullName()));
            acc.add(grade.getFinalRating(), grade.getRemarks());
        }
        return accumulator.values().stream()
                .map(SummaryAccumulator::toRow)
                .sorted(Comparator.comparing(GradeDtos.GradeSummaryRow::studentName))
                .toList();
    }

    private void publishGradeEvent(String type, Grade grade, Schedule schedule, Student student,
                                   BigDecimal previousGrade) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("gradeRecordId", grade.getId());
        data.put("studentId", student.getId());
        data.put("studentUserId", student.getUser().getId());
        data.put("subjectId", schedule.getSubject().getId());
        data.put("subjectCode", schedule.getSubject().getSubjectCode());
        data.put("subjectName", schedule.getSubject().getSubjectName());
        data.put("section", schedule.getSection());
        data.put("term", grade.getTerm());
        data.put("semester", grade.getSemester());
        data.put("academicYear", grade.getAcademicYear());
        data.put("finalRating", grade.getFinalRating() != null ? grade.getFinalRating().toPlainString() : null);
        data.put("remarks", grade.getRemarks() != null ? grade.getRemarks().name() : null);
        data.put("gradeLabel", Grade.label(grade.getRemarks(), grade.getFinalRating()));
        if (previousGrade != null) {
            data.put("previousGrade", previousGrade.toPlainString());
            data.put("newGrade", grade.getFinalRating() != null ? grade.getFinalRating().toPlainString() : null);
        }
        data.put("postedBy", currentUserService.requireCurrentUser().getFullName());
        eventPublisher.publish(type, data);
    }

    /**
     * Applies a numeric or special grade. INC and DRP records carry no numeric
     * final rating, while numeric grades are still marked PASSED or FAILED
     * automatically.
     */
    private void applyGradeValues(Grade grade, GradeDtos.GradeRequest request) {
        Grade.Remarks requested = parseRemarks(request.remarks());
        Grade.Remarks special = requested == Grade.Remarks.INCOMPLETE
                || requested == Grade.Remarks.DROPPED ? requested : null;
        BigDecimal rating = special == null
                ? Grade.computeFinalRating(request.midtermGrade(), request.finalGrade())
                : null;
        if (special == null && rating == null) {
            throw new BadRequestException(
                    "Enter a midterm or final grade, or mark the subject as INC or DROPPED.");
        }
        grade.setMidtermGrade(special == null ? request.midtermGrade() : null);
        grade.setFinalGrade(special == null ? request.finalGrade() : null);
        grade.setFinalRating(rating);
        grade.setRemarks(special != null ? special : Grade.computeRemarks(rating));
    }

    /**
     * A DRP grade drops the student from the class; replacing it with a numeric
     * or INC grade restores the active enrollment.
     */
    private void syncEnrollmentStatus(Grade grade) {
        enrollmentRepository.findByStudentIdAndScheduleId(
                        grade.getStudent().getId(), grade.getSchedule().getId())
                .ifPresent(enrollment -> {
                    if (grade.getRemarks() == Grade.Remarks.DROPPED) {
                        enrollment.setStatus(Enrollment.Status.DROPPED);
                    } else if (enrollment.getStatus() == Enrollment.Status.DROPPED) {
                        enrollment.setStatus(Enrollment.Status.ENROLLED);
                    }
                });
    }

    private Grade.Remarks parseRemarks(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Grade.Remarks.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid grade remarks filter.");
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static final class SummaryAccumulator {
        private final Long studentId;
        private final String studentNumber;
        private final String studentName;
        private BigDecimal total = BigDecimal.ZERO;
        private long count;
        private long passed;
        private long failed;
        private long incomplete;
        private long dropped;

        private SummaryAccumulator(Long studentId, String studentNumber, String studentName) {
            this.studentId = studentId;
            this.studentNumber = studentNumber;
            this.studentName = studentName;
        }

        private void add(BigDecimal rating, Grade.Remarks remarks) {
            if (rating != null) {
                total = total.add(rating);
                count++;
            }
            if (remarks == Grade.Remarks.PASSED) {
                passed++;
            } else if (remarks == Grade.Remarks.FAILED) {
                failed++;
            } else if (remarks == Grade.Remarks.INCOMPLETE) {
                incomplete++;
            } else if (remarks == Grade.Remarks.DROPPED) {
                dropped++;
            }
        }

        private GradeDtos.GradeSummaryRow toRow() {
            BigDecimal average = count == 0 ? null
                    : total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
            String remarks;
            if (failed > 0) {
                remarks = "WITH FAILED SUBJECTS";
            } else if (incomplete > 0) {
                remarks = "WITH INCOMPLETE GRADES";
            } else if (dropped > 0) {
                remarks = "WITH DROPPED SUBJECTS";
            } else {
                remarks = "PASSED";
            }
            return new GradeDtos.GradeSummaryRow(studentId, studentNumber, studentName,
                    count, average, remarks);
        }
    }
}
