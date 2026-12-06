package com.campuslink.dto;

import com.campuslink.entity.Attendance;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AttendanceDtos {

    private AttendanceDtos() {
    }

    public record AttendanceRequest(
            @NotNull(message = "Schedule is required") Long scheduleId,
            @NotNull(message = "Student is required") Long studentId,
            @NotNull(message = "Attendance date is required") LocalDate attendanceDate,
            @NotNull(message = "Status is required") Attendance.Status status,
            @Size(max = 255) String remarks
    ) {
    }

    public record AttendanceUpdateRequest(
            @NotNull(message = "Status is required") Attendance.Status status,
            @Size(max = 255) String remarks
    ) {
    }

    public record StudentMark(
            @NotNull(message = "Student is required") Long studentId,
            @NotNull(message = "Status is required") Attendance.Status status,
            @Size(max = 255) String remarks
    ) {
    }

    public record BulkAttendanceRequest(
            @NotNull(message = "Schedule is required") Long scheduleId,
            @NotNull(message = "Attendance date is required") LocalDate attendanceDate,
            @NotEmpty(message = "At least one student record is required") @Valid List<StudentMark> records
    ) {
    }

    public record AttendanceResponse(
            Long id,
            Long scheduleId,
            String subjectCode,
            String subjectName,
            String section,
            Long studentId,
            String studentNumber,
            String studentName,
            LocalDate attendanceDate,
            String status,
            String remarks,
            String recordedBy,
            LocalDateTime createdAt
    ) {
        public static AttendanceResponse from(Attendance attendance) {
            return new AttendanceResponse(
                    attendance.getId(),
                    attendance.getSchedule().getId(),
                    attendance.getSchedule().getSubject().getSubjectCode(),
                    attendance.getSchedule().getSubject().getSubjectName(),
                    attendance.getSchedule().getSection(),
                    attendance.getStudent().getId(),
                    attendance.getStudent().getStudentNumber(),
                    attendance.getStudent().getUser().getFullName(),
                    attendance.getAttendanceDate(),
                    attendance.getStatus().name(),
                    attendance.getRemarks(),
                    attendance.getRecordedBy() != null ? attendance.getRecordedBy().getFullName() : null,
                    attendance.getCreatedAt()
            );
        }
    }

    public record AttendanceSummary(
            Long studentId,
            String studentNumber,
            String studentName,
            long totalRecords,
            long present,
            long absent,
            long late,
            long excused,
            double attendanceRate
    ) {
    }

    public record AttendanceSummaryResponse(
            List<AttendanceSummary> rows,
            long totalSessions,
            double overallRate
    ) {
    }
}
