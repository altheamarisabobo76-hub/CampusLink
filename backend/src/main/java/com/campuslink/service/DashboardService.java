package com.campuslink.service;

import com.campuslink.dto.ActivityDtos;
import com.campuslink.dto.AnnouncementDtos;
import com.campuslink.dto.AttendanceDtos;
import com.campuslink.dto.DashboardDtos;
import com.campuslink.dto.GradeDtos;
import com.campuslink.dto.InstructorDtos;
import com.campuslink.dto.IntegrationDtos;
import com.campuslink.dto.NotificationDtos;
import com.campuslink.dto.ScheduleDtos;
import com.campuslink.dto.StudentDtos;
import com.campuslink.entity.Attendance;
import com.campuslink.entity.Announcement;
import com.campuslink.entity.Enrollment;
import com.campuslink.entity.EventLog;
import com.campuslink.entity.Grade;
import com.campuslink.entity.Instructor;
import com.campuslink.entity.Role;
import com.campuslink.entity.Schedule;
import com.campuslink.entity.Student;
import com.campuslink.entity.User;
import com.campuslink.repository.ActivityLogRepository;
import com.campuslink.repository.AnnouncementRepository;
import com.campuslink.repository.AttendanceRepository;
import com.campuslink.repository.ClassroomRepository;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.EventLogRepository;
import com.campuslink.repository.GradeRepository;
import com.campuslink.repository.InstructorRepository;
import com.campuslink.repository.NotificationRepository;
import com.campuslink.repository.ScheduleRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.repository.SubjectRepository;
import com.campuslink.repository.UserRepository;
import com.campuslink.security.CurrentUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class DashboardService {

    private static final DateTimeFormatter CHART_DATE = DateTimeFormatter.ofPattern("MMM d");

    private final StudentRepository studentRepository;
    private final InstructorRepository instructorRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;
    private final ClassroomRepository classroomRepository;
    private final ScheduleRepository scheduleRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceRepository attendanceRepository;
    private final GradeRepository gradeRepository;
    private final AnnouncementRepository announcementRepository;
    private final NotificationRepository notificationRepository;
    private final EventLogRepository eventLogRepository;
    private final ActivityLogRepository activityLogRepository;
    private final CurrentUserService currentUserService;
    private final AnnouncementService announcementService;
    private final AttendanceService attendanceService;
    private final GradeService gradeService;
    private final IntegrationService integrationService;

    public DashboardService(StudentRepository studentRepository,
                            InstructorRepository instructorRepository,
                            UserRepository userRepository,
                            SubjectRepository subjectRepository,
                            ClassroomRepository classroomRepository,
                            ScheduleRepository scheduleRepository,
                            EnrollmentRepository enrollmentRepository,
                            AttendanceRepository attendanceRepository,
                            GradeRepository gradeRepository,
                            AnnouncementRepository announcementRepository,
                            NotificationRepository notificationRepository,
                            EventLogRepository eventLogRepository,
                            ActivityLogRepository activityLogRepository,
                            CurrentUserService currentUserService,
                            AnnouncementService announcementService,
                            AttendanceService attendanceService,
                            GradeService gradeService,
                            IntegrationService integrationService) {
        this.studentRepository = studentRepository;
        this.instructorRepository = instructorRepository;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.classroomRepository = classroomRepository;
        this.scheduleRepository = scheduleRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.gradeRepository = gradeRepository;
        this.announcementRepository = announcementRepository;
        this.notificationRepository = notificationRepository;
        this.eventLogRepository = eventLogRepository;
        this.activityLogRepository = activityLogRepository;
        this.currentUserService = currentUserService;
        this.announcementService = announcementService;
        this.attendanceService = attendanceService;
        this.gradeService = gradeService;
        this.integrationService = integrationService;
    }

    @Transactional(readOnly = true)
    public String currentRole() {
        return currentUserService.getRole();
    }

    @Transactional(readOnly = true)
    public DashboardDtos.StudentDashboard studentDashboard() {        Student student = currentUserService.requireCurrentStudent();
        User user = student.getUser();
        List<Schedule> schedules = scheduleRepository.findByStudentEnrollment(
                student.getId(), Enrollment.Status.ENROLLED);
        List<ScheduleDtos.ScheduleResponse> weekly = schedules.stream().map(this::toSchedule).toList();
        String today = LocalDate.now().getDayOfWeek().name();
        List<ScheduleDtos.ScheduleResponse> todaySchedule = weekly.stream()
                .filter(s -> s.dayOfWeek().equals(today)).toList();

        AttendanceDtos.AttendanceSummaryResponse attendance = attendanceService.summary(null, null, null);
        AttendanceDtos.AttendanceSummary row = attendance.rows().isEmpty() ? null : attendance.rows().get(0);

        List<GradeDtos.GradeResponse> recentGrades = gradeRepository
                .search(student.getId(), null, null, null, null, null, null)
                .stream().limit(5).map(GradeDtos.GradeResponse::from).toList();

        List<AnnouncementDtos.AnnouncementResponse> announcements = announcementService.visibleForCurrentUser(5);
        List<NotificationDtos.NotificationResponse> notifications = notificationRepository
                .findTop100ByUserIdOrderByCreatedAtDesc(user.getId()).stream().limit(5)
                .map(NotificationDtos.NotificationResponse::from).toList();

        return new DashboardDtos.StudentDashboard(
                StudentDtos.StudentResponse.from(student),
                schedules.size(),
                attendance.overallRate(),
                gradeService.averageForStudent(student.getId()),
                notificationRepository.countByUserIdAndReadFalse(user.getId()),
                row != null ? row.present() : 0,
                row != null ? row.absent() : 0,
                row != null ? row.late() : 0,
                row != null ? row.excused() : 0,
                todaySchedule,
                weekly,
                recentGrades,
                announcements,
                notifications
        );
    }

    @Transactional(readOnly = true)
    public DashboardDtos.InstructorDashboard instructorDashboard() {
        Instructor instructor = currentUserService.requireCurrentInstructor();
        List<Schedule> schedules = scheduleRepository.search(
                null, instructor.getId(), null, null, null, null, null, null, null);
        List<ScheduleDtos.ScheduleResponse> responses = schedules.stream().map(this::toSchedule).toList();
        String today = LocalDate.now().getDayOfWeek().name();
        List<ScheduleDtos.ScheduleResponse> todaySchedule = responses.stream()
                .filter(s -> s.dayOfWeek().equals(today)).toList();

        Set<Long> studentIds = new LinkedHashSet<>();
        for (Schedule schedule : schedules) {
            enrollmentRepository.findByScheduleIdDetailed(schedule.getId())
                    .forEach(e -> studentIds.add(e.getStudent().getId()));
        }

        List<GradeDtos.GradeResponse> recentGrades = gradeRepository
                .search(null, null, null, instructor.getId(), null, null, null)
                .stream().limit(5).map(GradeDtos.GradeResponse::from).toList();

        List<DashboardDtos.ChartPoint> trend = buildAttendanceTrend(
                attendanceRepository.trend(LocalDate.now().minusDays(13), instructor.getId()));

        return new DashboardDtos.InstructorDashboard(
                InstructorDtos.InstructorResponse.from(instructor),
                schedules.size(),
                studentIds.size(),
                todaySchedule.size(),
                attendanceRepository.search(null, null, instructor.getId(), null, null, null).size(),
                todaySchedule,
                responses,
                recentGrades,
                announcementService.visibleForCurrentUser(5),
                notificationRepository.findTop100ByUserIdOrderByCreatedAtDesc(instructor.getUser().getId())
                        .stream().limit(5)
                        .map(NotificationDtos.NotificationResponse::from).toList(),
                trend
        );
    }

    @Transactional(readOnly = true)
    public DashboardDtos.AdminDashboard adminDashboard() {
        AttendanceDtos.AttendanceSummaryResponse attendance = attendanceService.summary(null, null, null);
        List<Grade> allGrades = gradeRepository.search(null, null, null, null, null, null, null);
        BigDecimal gradeAverage = average(allGrades);

        List<ScheduleDtos.ScheduleResponse> today = new ArrayList<>();
        String todayDay = LocalDate.now().getDayOfWeek().name();
        for (Schedule schedule : scheduleRepository.findActive(
                Schedule.Status.ACTIVE, Schedule.Day.valueOf(todayDay))) {
            today.add(toSchedule(schedule));
        }

        return new DashboardDtos.AdminDashboard(
                studentRepository.count(),
                instructorRepository.count(),
                subjectRepository.count(),
                classroomRepository.count(),
                scheduleRepository.count(),
                enrollmentRepository.count(),
                announcementRepository.countByStatus(Announcement.Status.PUBLISHED),
                attendance.overallRate(),
                gradeAverage,
                toChartPoints(studentRepository.countByProgram()),
                buildAttendanceTrend(attendanceRepository.trend(LocalDate.now().minusDays(13), null)),
                toChartPoints(gradeRepository.countByRemarksGrouped()),
                today,
                activityLogRepository.findTop10ByOrderByCreatedAtDesc()
                        .stream().map(ActivityDtos.ActivityResponse::from).toList(),
                announcementService.visibleForCurrentUser(5)
        );
    }

    @Transactional(readOnly = true)
    public DashboardDtos.SystemDashboard systemDashboard() {
        IntegrationDtos.IntegrationStatus status = integrationService.status();
        List<DashboardDtos.ChartPoint> usersByRole = List.of(
                new DashboardDtos.ChartPoint("Students",
                        userRepository.countByRole_Name(Role.RoleName.STUDENT)),
                new DashboardDtos.ChartPoint("Instructors",
                        userRepository.countByRole_Name(Role.RoleName.INSTRUCTOR)),
                new DashboardDtos.ChartPoint("Administrators",
                        userRepository.countByRole_Name(Role.RoleName.ADMIN)),
                new DashboardDtos.ChartPoint("System Admins",
                        userRepository.countByRole_Name(Role.RoleName.SYSTEM_ADMIN))
        );

        return new DashboardDtos.SystemDashboard(
                userRepository.count(),
                userRepository.countByRole_Name(Role.RoleName.STUDENT),
                userRepository.countByRole_Name(Role.RoleName.INSTRUCTOR),
                userRepository.countByRole_Name(Role.RoleName.ADMIN),
                userRepository.countByRole_Name(Role.RoleName.SYSTEM_ADMIN),
                userRepository.countByStatus(User.Status.ACTIVE),
                userRepository.countByStatus(User.Status.LOCKED),
                eventLogRepository.count(),
                eventLogRepository.countByStatus(EventLog.Status.PUBLISHED),
                eventLogRepository.countByStatus(EventLog.Status.CONSUMED),
                eventLogRepository.countByStatus(EventLog.Status.FAILED),
                status.databaseConnected(),
                status.rabbitEnabled(),
                status.rabbitConnected(),
                usersByRole,
                eventLogRepository.findTop100ByOrderByCreatedAtDesc().stream().limit(8)
                        .map(IntegrationDtos.EventLogResponse::from).toList(),
                activityLogRepository.findTop10ByOrderByCreatedAtDesc()
                        .stream().map(ActivityDtos.ActivityResponse::from).toList()
        );
    }

    private List<DashboardDtos.ChartPoint> buildAttendanceTrend(List<Object[]> rows) {
        Map<LocalDate, long[]> byDate = new LinkedHashMap<>();
        for (Object[] row : rows) {
            LocalDate date = (LocalDate) row[0];
            Attendance.Status status = (Attendance.Status) row[1];
            long count = ((Number) row[2]).longValue();
            long[] values = byDate.computeIfAbsent(date, key -> new long[2]);
            if (status == Attendance.Status.PRESENT || status == Attendance.Status.LATE) {
                values[0] += count;
            }
            values[1] += count;
        }
        List<DashboardDtos.ChartPoint> points = new ArrayList<>();
        byDate.forEach((date, values) -> {
            double rate = values[1] == 0 ? 0 : BigDecimal.valueOf(values[0] * 100.0 / values[1])
                    .setScale(1, RoundingMode.HALF_UP).doubleValue();
            points.add(new DashboardDtos.ChartPoint(date.format(CHART_DATE), rate));
        });
        return points;
    }

    private List<DashboardDtos.ChartPoint> toChartPoints(List<Object[]> rows) {
        List<DashboardDtos.ChartPoint> points = new ArrayList<>();
        for (Object[] row : rows) {
            points.add(new DashboardDtos.ChartPoint(String.valueOf(row[0]),
                    ((Number) row[1]).doubleValue()));
        }
        return points;
    }

    private BigDecimal average(List<Grade> grades) {
        List<BigDecimal> ratings = grades.stream().map(Grade::getFinalRating)
                .filter(Objects::nonNull).toList();
        if (ratings.isEmpty()) {
            return null;
        }
        BigDecimal sum = ratings.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(ratings.size()), 2, RoundingMode.HALF_UP);
    }

    private ScheduleDtos.ScheduleResponse toSchedule(Schedule schedule) {
        return ScheduleDtos.ScheduleResponse.from(schedule,
                enrollmentRepository.countByScheduleIdAndStatus(schedule.getId(), Enrollment.Status.ENROLLED));
    }
}
