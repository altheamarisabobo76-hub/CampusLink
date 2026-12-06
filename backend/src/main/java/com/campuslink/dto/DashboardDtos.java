package com.campuslink.dto;

import java.math.BigDecimal;
import java.util.List;

public final class DashboardDtos {

    private DashboardDtos() {
    }

    public record ChartPoint(String label, double value) {
    }

    public record StudentDashboard(
            StudentDtos.StudentResponse profile,
            long enrolledSubjects,
            double attendanceRate,
            BigDecimal gwa,
            long unreadNotifications,
            long presentCount,
            long absentCount,
            long lateCount,
            long excusedCount,
            List<ScheduleDtos.ScheduleResponse> todaySchedule,
            List<ScheduleDtos.ScheduleResponse> weeklySchedule,
            List<GradeDtos.GradeResponse> recentGrades,
            List<AnnouncementDtos.AnnouncementResponse> announcements,
            List<NotificationDtos.NotificationResponse> notifications
    ) {
    }

    public record InstructorDashboard(
            InstructorDtos.InstructorResponse profile,
            long assignedClasses,
            long totalStudents,
            long todayClasses,
            long attendanceRecorded,
            List<ScheduleDtos.ScheduleResponse> todaySchedule,
            List<ScheduleDtos.ScheduleResponse> assignedSchedules,
            List<GradeDtos.GradeResponse> recentGrades,
            List<AnnouncementDtos.AnnouncementResponse> announcements,
            List<NotificationDtos.NotificationResponse> notifications,
            List<ChartPoint> attendanceTrend
    ) {
    }

    public record AdminDashboard(
            long totalStudents,
            long totalInstructors,
            long totalSubjects,
            long totalClassrooms,
            long totalSchedules,
            long totalEnrollments,
            long publishedAnnouncements,
            double attendanceRate,
            BigDecimal gradeAverage,
            List<ChartPoint> studentsByProgram,
            List<ChartPoint> attendanceTrend,
            List<ChartPoint> gradeDistribution,
            List<ScheduleDtos.ScheduleResponse> todaySchedule,
            List<ActivityDtos.ActivityResponse> recentActivities,
            List<AnnouncementDtos.AnnouncementResponse> announcements
    ) {
    }

    public record SystemDashboard(
            long totalUsers,
            long students,
            long instructors,
            long admins,
            long systemAdmins,
            long activeUsers,
            long lockedUsers,
            long totalEvents,
            long publishedEvents,
            long consumedEvents,
            long failedEvents,
            boolean databaseConnected,
            boolean rabbitEnabled,
            boolean rabbitConnected,
            List<ChartPoint> usersByRole,
            List<IntegrationDtos.EventLogResponse> recentEvents,
            List<ActivityDtos.ActivityResponse> recentActivities
    ) {
    }
}
