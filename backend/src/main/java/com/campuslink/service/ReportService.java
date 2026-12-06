package com.campuslink.service;

import com.campuslink.dto.AttendanceDtos;
import com.campuslink.dto.DashboardDtos;
import com.campuslink.dto.GradeDtos;
import com.campuslink.dto.ReportDtos;
import com.campuslink.dto.ScheduleDtos;
import com.campuslink.dto.StudentDtos;
import com.campuslink.entity.Announcement;
import com.campuslink.entity.Attendance;
import com.campuslink.entity.Grade;
import com.campuslink.entity.Schedule;
import com.campuslink.entity.Student;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.repository.AnnouncementRepository;
import com.campuslink.repository.AttendanceRepository;
import com.campuslink.repository.ClassroomRepository;
import com.campuslink.repository.EnrollmentRepository;
import com.campuslink.repository.GradeRepository;
import com.campuslink.repository.InstructorRepository;
import com.campuslink.repository.ScheduleRepository;
import com.campuslink.repository.StudentRepository;
import com.campuslink.repository.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ReportService {

    private static final DateTimeFormatter CHART_DATE = DateTimeFormatter.ofPattern("MMM d");

    private final StudentRepository studentRepository;
    private final InstructorRepository instructorRepository;
    private final SubjectRepository subjectRepository;
    private final ClassroomRepository classroomRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ScheduleRepository scheduleRepository;
    private final GradeRepository gradeRepository;
    private final AnnouncementRepository announcementRepository;
    private final AttendanceRepository attendanceRepository;
    private final AttendanceService attendanceService;
    private final GradeService gradeService;
    private final ScheduleService scheduleService;

    public ReportService(StudentRepository studentRepository,
                         InstructorRepository instructorRepository,
                         SubjectRepository subjectRepository,
                         ClassroomRepository classroomRepository,
                         EnrollmentRepository enrollmentRepository,
                         ScheduleRepository scheduleRepository,
                         GradeRepository gradeRepository,
                         AnnouncementRepository announcementRepository,
                         AttendanceRepository attendanceRepository,
                         AttendanceService attendanceService,
                         GradeService gradeService,
                         ScheduleService scheduleService) {
        this.studentRepository = studentRepository;
        this.instructorRepository = instructorRepository;
        this.subjectRepository = subjectRepository;
        this.classroomRepository = classroomRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.scheduleRepository = scheduleRepository;
        this.gradeRepository = gradeRepository;
        this.announcementRepository = announcementRepository;
        this.attendanceRepository = attendanceRepository;
        this.attendanceService = attendanceService;
        this.gradeService = gradeService;
        this.scheduleService = scheduleService;
    }

    @Transactional(readOnly = true)
    public ReportDtos.ReportOverview overview() {
        AttendanceDtos.AttendanceSummaryResponse attendance = attendanceService.summary(null, null, null);
        List<Grade> allGrades = gradeRepository.search(null, null, null, null, null, null, null);

        return new ReportDtos.ReportOverview(
                studentRepository.count(),
                instructorRepository.count(),
                subjectRepository.count(),
                classroomRepository.count(),
                enrollmentRepository.count(),
                scheduleRepository.countByStatus(Schedule.Status.ACTIVE),
                announcementRepository.countByStatus(Announcement.Status.PUBLISHED),
                attendance.overallRate(),
                average(allGrades.stream().map(Grade::getFinalRating).toList()),
                toChartPoints(studentRepository.countByProgram()),
                toChartPoints(gradeRepository.countByRemarksGrouped()),
                buildAttendanceTrend(attendanceRepository.trend(LocalDate.now().minusDays(13), null))
        );
    }

    @Transactional(readOnly = true)
    public ReportDtos.AttendanceReport attendanceReport(LocalDate from, LocalDate to, Long scheduleId) {
        AttendanceDtos.AttendanceSummaryResponse summary = attendanceService.summary(from, to, scheduleId);
        return new ReportDtos.AttendanceReport(from, to, summary.rows(),
                summary.totalSessions(), summary.overallRate());
    }

    @Transactional(readOnly = true)
    public ReportDtos.GradeReport gradeReport(String semester, String academicYear, Long subjectId) {
        List<GradeDtos.GradeResponse> rows = gradeService.list(null, null, subjectId,
                semester, academicYear, null);
        Map<String, List<BigDecimal>> bySubject = new LinkedHashMap<>();
        for (GradeDtos.GradeResponse row : rows) {
            if (row.finalRating() != null) {
                bySubject.computeIfAbsent(row.subjectCode(), key -> new ArrayList<>()).add(row.finalRating());
            }
        }
        List<DashboardDtos.ChartPoint> subjectAverages = new ArrayList<>();
        bySubject.forEach((subject, ratings) -> subjectAverages.add(new DashboardDtos.ChartPoint(
                subject, average(ratings).doubleValue())));
        return new ReportDtos.GradeReport(rows, subjectAverages,
                average(rows.stream().map(GradeDtos.GradeResponse::finalRating).toList()));
    }

    @Transactional(readOnly = true)
    public ReportDtos.ScheduleReport scheduleReport(String semester, String academicYear, String section) {
        List<ScheduleDtos.ScheduleResponse> rows = scheduleService.list(null, null, null, null,
                section, semester, academicYear, null, null);
        return new ReportDtos.ScheduleReport(rows);
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.AcademicRecord> academicRecords(Long studentId) {
        List<Student> students;
        if (studentId != null) {
            Student student = studentRepository.findById(studentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
            students = List.of(student);
        } else {
            students = studentRepository.findAllDetailed();
        }

        List<Grade> grades = gradeRepository.search(null, null, null, null, null, null, null);
        Map<Long, List<Grade>> byStudent = new LinkedHashMap<>();
        for (Grade grade : grades) {
            byStudent.computeIfAbsent(grade.getStudent().getId(), key -> new ArrayList<>()).add(grade);
        }

        List<ReportDtos.AcademicRecord> records = new ArrayList<>();
        for (Student student : students) {
            List<Grade> studentGrades = byStudent.getOrDefault(student.getId(), List.of());
            long passed = studentGrades.stream().filter(g -> g.getRemarks() == Grade.Remarks.PASSED).count();
            long failed = studentGrades.stream().filter(g -> g.getRemarks() == Grade.Remarks.FAILED).count();
            BigDecimal gwa = average(studentGrades.stream().map(Grade::getFinalRating).toList());
            records.add(new ReportDtos.AcademicRecord(
                    student.getId(),
                    student.getStudentNumber(),
                    student.getUser().getFullName(),
                    student.getProgram(),
                    student.getYearLevel(),
                    student.getSection(),
                    studentGrades.size(),
                    gwa,
                    passed,
                    failed,
                    studentGrades.stream().map(GradeDtos.GradeResponse::from).toList()
            ));
        }
        return records;
    }

    @Transactional(readOnly = true)
    public List<StudentDtos.StudentResponse> students() {
        return studentRepository.findAllDetailed().stream().map(StudentDtos.StudentResponse::from).toList();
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
        byDate.forEach((date, values) -> points.add(new DashboardDtos.ChartPoint(
                date.format(CHART_DATE),
                values[1] == 0 ? 0 : BigDecimal.valueOf(values[0] * 100.0 / values[1])
                        .setScale(1, RoundingMode.HALF_UP).doubleValue())));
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

    private BigDecimal average(List<BigDecimal> values) {
        List<BigDecimal> filtered = values.stream().filter(Objects::nonNull).toList();
        if (filtered.isEmpty()) {
            return null;
        }
        BigDecimal sum = filtered.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(filtered.size()), 2, RoundingMode.HALF_UP);
    }
}
