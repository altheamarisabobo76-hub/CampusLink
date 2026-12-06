package com.campuslink.controller;

import com.campuslink.dto.ReportDtos;
import com.campuslink.dto.StudentDtos;
import com.campuslink.service.ReportExportService;
import com.campuslink.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
public class ReportController {

    private final ReportService reportService;
    private final ReportExportService reportExportService;

    public ReportController(ReportService reportService, ReportExportService reportExportService) {
        this.reportService = reportService;
        this.reportExportService = reportExportService;
    }

    @GetMapping("/overview")
    public ReportDtos.ReportOverview overview() {
        return reportService.overview();
    }

    @GetMapping("/attendance")
    public ReportDtos.AttendanceReport attendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long scheduleId) {
        return reportService.attendanceReport(from, to, scheduleId);
    }

    @GetMapping("/grades")
    public ReportDtos.GradeReport grades(
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) Long subjectId) {
        return reportService.gradeReport(semester, academicYear, subjectId);
    }

    @GetMapping("/schedules")
    public ReportDtos.ScheduleReport schedules(
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String section) {
        return reportService.scheduleReport(semester, academicYear, section);
    }

    @GetMapping("/academic-records")
    public List<ReportDtos.AcademicRecord> academicRecords(
            @RequestParam(required = false) Long studentId) {
        return reportService.academicRecords(studentId);
    }

    @GetMapping("/students")
    public List<StudentDtos.StudentResponse> students() {
        return reportService.students();
    }

    @GetMapping("/export/attendance")
    public ResponseEntity<byte[]> exportAttendance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long scheduleId,
            @RequestParam(defaultValue = "csv") String format) {
        ReportExportService.ExportFile file = "pdf".equalsIgnoreCase(format)
                ? reportExportService.attendancePdf(from, to, scheduleId)
                : reportExportService.attendanceCsv(from, to, scheduleId);
        return download(file);
    }

    @GetMapping("/export/grades")
    public ResponseEntity<byte[]> exportGrades(
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(defaultValue = "csv") String format) {
        ReportExportService.ExportFile file = "pdf".equalsIgnoreCase(format)
                ? reportExportService.gradesPdf(semester, academicYear, subjectId)
                : reportExportService.gradesCsv(semester, academicYear, subjectId);
        return download(file);
    }

    @GetMapping("/export/schedules")
    public ResponseEntity<byte[]> exportSchedules(
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String academicYear,
            @RequestParam(required = false) String section,
            @RequestParam(defaultValue = "csv") String format) {
        ReportExportService.ExportFile file = "pdf".equalsIgnoreCase(format)
                ? reportExportService.schedulesPdf(semester, academicYear, section)
                : reportExportService.schedulesCsv(semester, academicYear, section);
        return download(file);
    }

    @GetMapping("/export/academic-records")
    public ResponseEntity<byte[]> exportAcademicRecords(
            @RequestParam(required = false) Long studentId,
            @RequestParam(defaultValue = "csv") String format) {
        ReportExportService.ExportFile file = "pdf".equalsIgnoreCase(format)
                ? reportExportService.academicRecordsPdf(studentId)
                : reportExportService.academicRecordsCsv(studentId);
        return download(file);
    }

    private ResponseEntity<byte[]> download(ReportExportService.ExportFile file) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(file.contentType()));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(file.filename()).build());
        headers.setCacheControl("no-store, no-cache, must-revalidate");
        headers.setContentLength(file.content().length);
        return ResponseEntity.ok().headers(headers).body(file.content());
    }
}
