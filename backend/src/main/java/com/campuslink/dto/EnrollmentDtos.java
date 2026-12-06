package com.campuslink.dto;

import com.campuslink.entity.Enrollment;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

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

    public record EnrollmentResponse(
            Long id,
            Long studentId,
            String studentNumber,
            String studentName,
            Long scheduleId,
            String subjectCode,
            String subjectName,
            String section,
            String dayOfWeek,
            String startTime,
            String endTime,
            String instructorName,
            String roomName,
            String status,
            LocalDateTime enrolledAt
    ) {
        public static EnrollmentResponse from(Enrollment enrollment) {
            return new EnrollmentResponse(
                    enrollment.getId(),
                    enrollment.getStudent().getId(),
                    enrollment.getStudent().getStudentNumber(),
                    enrollment.getStudent().getUser().getFullName(),
                    enrollment.getSchedule().getId(),
                    enrollment.getSchedule().getSubject().getSubjectCode(),
                    enrollment.getSchedule().getSubject().getSubjectName(),
                    enrollment.getSchedule().getSection(),
                    enrollment.getSchedule().getDayOfWeek().name(),
                    enrollment.getSchedule().getStartTime().format(TIME_FORMAT),
                    enrollment.getSchedule().getEndTime().format(TIME_FORMAT),
                    enrollment.getSchedule().getInstructor().getUser().getFullName(),
                    enrollment.getSchedule().getClassroom().getRoomName(),
                    enrollment.getStatus().name(),
                    enrollment.getEnrolledAt()
            );
        }
    }
}
