package com.campuslink.dto;

import com.campuslink.entity.Enrollment;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class EnrollmentDtos {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private EnrollmentDtos() {
    }

    public record EnrollmentRequest(
            @NotNull(message = "Student is required") Long studentId,
            @NotNull(message = "Schedule is required") Long scheduleId,
            String status
    ) {
    }

    /**
     * Used by the enrollment wizard: one student can be assigned several class
     * schedules (and therefore several subjects) in a single confirmed action.
     */
    public record BulkEnrollmentRequest(
            @NotNull(message = "Student is required") Long studentId,
            @NotEmpty(message = "Select at least one class schedule")
            List<@NotNull(message = "Schedule is required") Long> scheduleIds,
            String status
    ) {
    }

    public record EnrollmentResponse(
            Long id,
            Long studentId,
            String studentNumber,
            String studentName,
            Long scheduleId,
            Long subjectId,
            String subjectCode,
            String subjectName,
            Integer units,
            String section,
            String dayOfWeek,
            String startTime,
            String endTime,
            String instructorName,
            String roomName,
            String status,
            String academicYear,
            String semester,
            LocalDateTime enrolledAt
    ) {
        public static EnrollmentResponse from(Enrollment enrollment) {
            return new EnrollmentResponse(
                    enrollment.getId(),
                    enrollment.getStudent().getId(),
                    enrollment.getStudent().getStudentNumber(),
                    enrollment.getStudent().getUser().getFullName(),
                    enrollment.getSchedule().getId(),
                    enrollment.getSchedule().getSubject().getId(),
                    enrollment.getSchedule().getSubject().getSubjectCode(),
                    enrollment.getSchedule().getSubject().getSubjectName(),
                    enrollment.getSchedule().getSubject().getUnits(),
                    enrollment.getSchedule().getSection(),
                    enrollment.getSchedule().getDayOfWeek().name(),
                    enrollment.getSchedule().getStartTime().format(TIME_FORMAT),
                    enrollment.getSchedule().getEndTime().format(TIME_FORMAT),
                    enrollment.getSchedule().getInstructor().getUser().getFullName(),
                    enrollment.getSchedule().getClassroom().getRoomName(),
                    enrollment.getStatus().name(),
                    enrollment.getSchedule().getAcademicYear(),
                    enrollment.getSchedule().getSemester(),
                    enrollment.getEnrolledAt()
            );
        }
    }

    public record BulkEnrollmentResponse(
            Long studentId,
            String studentNumber,
            String studentName,
            int created,
            int totalUnits,
            String academicYear,
            String semester,
            List<EnrollmentResponse> enrollments
    ) {
    }
}
