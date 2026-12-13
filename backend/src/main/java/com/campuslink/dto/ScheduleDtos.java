package com.campuslink.dto;

import com.campuslink.entity.Enrollment;
import com.campuslink.entity.Schedule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class ScheduleDtos {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private ScheduleDtos() {
    }

    public record ScheduleRequest(
            @NotNull(message = "Subject is required") Long subjectId,
            @NotNull(message = "Instructor is required") Long instructorId,
            @NotNull(message = "Classroom is required") Long classroomId,
            @NotNull(message = "Day is required") Schedule.Day dayOfWeek,
            @NotNull(message = "Start time is required") LocalTime startTime,
            @NotNull(message = "End time is required") LocalTime endTime,
            @NotBlank(message = "Section is required") String section,
            @NotBlank(message = "Semester is required") String semester,
            @NotBlank(message = "Academic year is required") String academicYear,
            String status
    ) {
    }

    public record ScheduleResponse(
            Long id,
            Long subjectId,
            String subjectCode,
            String subjectName,
            Integer units,
            Long instructorId,
            String instructorName,
            Long classroomId,
            String roomCode,
            String roomName,
            String building,
            String dayOfWeek,
            String startTime,
            String endTime,
            String section,
            String semester,
            String academicYear,
            String status,
            long enrolledCount,
            int classroomCapacity
    ) {
        public static ScheduleResponse from(Schedule schedule, long enrolledCount) {
            return new ScheduleResponse(
                    schedule.getId(),
                    schedule.getSubject().getId(),
                    schedule.getSubject().getSubjectCode(),
                    schedule.getSubject().getSubjectName(),
                    schedule.getSubject().getUnits(),
                    schedule.getInstructor().getId(),
                    schedule.getInstructor().getUser().getFullName(),
                    schedule.getClassroom().getId(),
                    schedule.getClassroom().getRoomCode(),
                    schedule.getClassroom().getRoomName(),
                    schedule.getClassroom().getBuilding(),
                    schedule.getDayOfWeek().name(),
                    schedule.getStartTime().format(TIME_FORMAT),
                    schedule.getEndTime().format(TIME_FORMAT),
                    schedule.getSection(),
                    schedule.getSemester(),
                    schedule.getAcademicYear(),
                    schedule.getStatus().name(),
                    enrolledCount,
                    schedule.getClassroom().getCapacity() == null ? 0 : schedule.getClassroom().getCapacity()
            );
        }
    }

    public record ScheduleStudentResponse(
            Long enrollmentId,
            Long studentId,
            String studentNumber,
            String fullName,
            String email,
            String program,
            Integer yearLevel,
            String section,
            String status
    ) {
        public static ScheduleStudentResponse from(Enrollment enrollment) {
            return new ScheduleStudentResponse(
                    enrollment.getId(),
                    enrollment.getStudent().getId(),
                    enrollment.getStudent().getStudentNumber(),
                    enrollment.getStudent().getUser().getFullName(),
                    enrollment.getStudent().getUser().getEmail(),
                    enrollment.getStudent().getProgram(),
                    enrollment.getStudent().getYearLevel(),
                    enrollment.getStudent().getSection(),
                    enrollment.getStatus().name()
            );
        }
    }
}
