package com.campuslink.dto;

import com.campuslink.entity.Grade;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class GradeDtos {

    private GradeDtos() {
    }

    public record GradeRequest(
            @NotNull(message = "Schedule is required") Long scheduleId,
            @NotNull(message = "Student is required") Long studentId,
            @NotBlank(message = "Term is required") String term,
            @NotBlank(message = "Academic year is required") String academicYear,
            @NotBlank(message = "Semester is required") String semester,
            @DecimalMin(value = "1.00", message = "Grade must be between 1.00 and 5.00")
            @DecimalMax(value = "5.00", message = "Grade must be between 1.00 and 5.00")
            BigDecimal midtermGrade,
            @DecimalMin(value = "1.00", message = "Grade must be between 1.00 and 5.00")
            @DecimalMax(value = "5.00", message = "Grade must be between 1.00 and 5.00")
            BigDecimal finalGrade,
            String remarks
    ) {
    }

    public record GradeResponse(
            Long id,
            Long studentId,
            String studentNumber,
            String studentName,
            Long scheduleId,
            String subjectCode,
            String subjectName,
            String section,
            String instructorName,
            String term,
            String academicYear,
            String semester,
            BigDecimal midtermGrade,
            BigDecimal finalGrade,
            BigDecimal finalRating,
            String gradeLabel,
            String remarks,
            String submittedBy,
            LocalDateTime updatedAt
    ) {
        public static GradeResponse from(Grade grade) {
            return new GradeResponse(
                    grade.getId(),
                    grade.getStudent().getId(),
                    grade.getStudent().getStudentNumber(),
                    grade.getStudent().getUser().getFullName(),
                    grade.getSchedule().getId(),
                    grade.getSchedule().getSubject().getSubjectCode(),
                    grade.getSchedule().getSubject().getSubjectName(),
                    grade.getSchedule().getSection(),
                    grade.getSchedule().getInstructor().getUser().getFullName(),
                    grade.getTerm(),
                    grade.getAcademicYear(),
                    grade.getSemester(),
                    grade.getMidtermGrade(),
                    grade.getFinalGrade(),
                    grade.getFinalRating(),
                    Grade.label(grade.getRemarks(), grade.getFinalRating()),
                    grade.getRemarks() != null ? grade.getRemarks().name() : null,
                    grade.getSubmittedBy() != null ? grade.getSubmittedBy().getFullName() : null,
                    grade.getUpdatedAt()
            );
        }
    }

    public record GradeSummaryRow(
            Long studentId,
            String studentNumber,
            String studentName,
            long subjectsGraded,
            BigDecimal averageRating,
            String remarks
    ) {
    }
}
