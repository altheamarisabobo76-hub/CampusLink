package com.campuslink.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ReportDtos {

    private ReportDtos() {
    }

    public record ReportOverview(
            long totalStudents,
            long totalInstructors,
            long totalSubjects,
            long totalClassrooms,
            long totalEnrollments,
            long activeSchedules,
            long publishedAnnouncements,
            double attendanceRate,
            BigDecimal gradeAverage,
            List<DashboardDtos.ChartPoint> studentsByProgram,
            List<DashboardDtos.ChartPoint> gradeDistribution,
            List<DashboardDtos.ChartPoint> attendanceTrend
    ) {
    }

    public record AttendanceReport(
            LocalDate from,
            LocalDate to,
            List<AttendanceDtos.AttendanceSummary> rows,
            long totalSessions,
            double overallRate
    ) {
    }

    public record GradeReport(
            List<GradeDtos.GradeResponse> rows,
            List<DashboardDtos.ChartPoint> subjectAverages,
            BigDecimal overallAverage
    ) {
    }

    public record ScheduleReport(
            List<ScheduleDtos.ScheduleResponse> rows
    ) {
    }

    public record AcademicRecord(
            Long studentId,
            String studentNumber,
            String studentName,
            String program,
            Integer yearLevel,
            String section,
            long subjectsGraded,
            BigDecimal gwa,
            long passed,
            long failed,
            List<GradeDtos.GradeResponse> records
    ) {
    }
}
