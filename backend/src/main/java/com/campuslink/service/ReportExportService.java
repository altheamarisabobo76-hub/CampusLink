package com.campuslink.service;

import com.campuslink.dto.AttendanceDtos;
import com.campuslink.dto.GradeDtos;
import com.campuslink.dto.ReportDtos;
import com.campuslink.dto.ScheduleDtos;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReportExportService {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("MMM d, yyyy HH:mm");

    private final ReportService reportService;

    public ReportExportService(ReportService reportService) {
        this.reportService = reportService;
    }

    public ExportFile attendanceCsv(LocalDate from, LocalDate to, Long scheduleId) {
        ReportDtos.AttendanceReport report = reportService.attendanceReport(from, to, scheduleId);
        List<String> headers = List.of("Student Number", "Student Name", "Total Records",
                "Present", "Absent", "Late", "Excused", "Attendance Rate (%)");
        List<List<String>> rows = new ArrayList<>();
        for (AttendanceDtos.AttendanceSummary row : report.rows()) {
            rows.add(List.of(
                    safe(row.studentNumber()),
                    safe(row.studentName()),
                    String.valueOf(row.totalRecords()),
                    String.valueOf(row.present()),
                    String.valueOf(row.absent()),
                    String.valueOf(row.late()),
                    String.valueOf(row.excused()),
                    String.valueOf(row.attendanceRate())
            ));
        }
        String csv = csv(headers, rows,
                "Attendance Report", "Date Range: " + range(from, to)
                        + " | Overall Rate: " + report.overallRate() + "%");
        return new ExportFile("campuslink-attendance-" + LocalDateTime.now().format(STAMP) + ".csv",
                "text/csv", csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public ExportFile attendancePdf(LocalDate from, LocalDate to, Long scheduleId) {
        ReportDtos.AttendanceReport report = reportService.attendanceReport(from, to, scheduleId);
        List<String> headers = List.of("Student No.", "Student Name", "Total",
                "Present", "Absent", "Late", "Excused", "Rate");
        List<List<String>> rows = new ArrayList<>();
        for (AttendanceDtos.AttendanceSummary row : report.rows()) {
            rows.add(List.of(
                    safe(row.studentNumber()),
                    safe(row.studentName()),
                    String.valueOf(row.totalRecords()),
                    String.valueOf(row.present()),
                    String.valueOf(row.absent()),
                    String.valueOf(row.late()),
                    String.valueOf(row.excused()),
                    row.attendanceRate() + "%"
            ));
        }
        byte[] pdf = pdf("Attendance Report",
                "Date Range: " + range(from, to) + "    Overall Rate: " + report.overallRate() + "%",
                headers, rows);
        return new ExportFile("campuslink-attendance-" + LocalDateTime.now().format(STAMP) + ".pdf",
                "application/pdf", pdf);
    }

    public ExportFile gradesCsv(String semester, String academicYear, Long subjectId) {
        ReportDtos.GradeReport report = reportService.gradeReport(semester, academicYear, subjectId);
        List<String> headers = List.of("Student Number", "Student Name", "Subject Code", "Subject",
                "Section", "Instructor", "Term", "Academic Year", "Semester", "Final Rating", "Remarks");
        List<List<String>> rows = new ArrayList<>();
        for (GradeDtos.GradeResponse row : report.rows()) {
            rows.add(List.of(
                    safe(row.studentNumber()),
                    safe(row.studentName()),
                    safe(row.subjectCode()),
                    safe(row.subjectName()),
                    safe(row.section()),
                    safe(row.instructorName()),
                    safe(row.term()),
                    safe(row.academicYear()),
                    safe(row.semester()),
                    decimal(row.finalRating()),
                    safe(row.remarks())
            ));
        }
        String csv = csv(headers, rows, "Grade Report",
                "Semester: " + safe(semester) + " | Academic Year: " + safe(academicYear)
                        + " | Overall Average: " + decimal(report.overallAverage()));
        return new ExportFile("campuslink-grades-" + LocalDateTime.now().format(STAMP) + ".csv",
                "text/csv", csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public ExportFile gradesPdf(String semester, String academicYear, Long subjectId) {
        ReportDtos.GradeReport report = reportService.gradeReport(semester, academicYear, subjectId);
        List<String> headers = List.of("Student No.", "Student Name", "Subject",
                "Section", "Term", "Rating", "Remarks");
        List<List<String>> rows = new ArrayList<>();
        for (GradeDtos.GradeResponse row : report.rows()) {
            rows.add(List.of(
                    safe(row.studentNumber()),
                    safe(row.studentName()),
                    safe(row.subjectCode()),
                    safe(row.section()),
                    safe(row.term()),
                    decimal(row.finalRating()),
                    safe(row.remarks())
            ));
        }
        byte[] pdf = pdf("Grade Report",
                "Semester: " + safe(semester) + "    Academic Year: " + safe(academicYear)
                        + "    Overall Average: " + decimal(report.overallAverage()),
                headers, rows);
        return new ExportFile("campuslink-grades-" + LocalDateTime.now().format(STAMP) + ".pdf",
                "application/pdf", pdf);
    }

    public ExportFile schedulesCsv(String semester, String academicYear, String section) {
        ReportDtos.ScheduleReport report = reportService.scheduleReport(semester, academicYear, section);
        List<String> headers = List.of("Subject Code", "Subject", "Section", "Day", "Start",
                "End", "Room", "Instructor", "Semester", "Academic Year", "Status", "Enrolled");
        List<List<String>> rows = new ArrayList<>();
        for (ScheduleDtos.ScheduleResponse row : report.rows()) {
            rows.add(List.of(
                    safe(row.subjectCode()),
                    safe(row.subjectName()),
                    safe(row.section()),
                    safe(row.dayOfWeek()),
                    safe(row.startTime()),
                    safe(row.endTime()),
                    safe(row.roomCode()),
                    safe(row.instructorName()),
                    safe(row.semester()),
                    safe(row.academicYear()),
                    safe(row.status()),
                    String.valueOf(row.enrolledCount())
            ));
        }
        String csv = csv(headers, rows, "Class Schedule Report",
                "Semester: " + safe(semester) + " | Academic Year: " + safe(academicYear)
                        + " | Section: " + safe(section));
        return new ExportFile("campuslink-schedules-" + LocalDateTime.now().format(STAMP) + ".csv",
                "text/csv", csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public ExportFile schedulesPdf(String semester, String academicYear, String section) {
        ReportDtos.ScheduleReport report = reportService.scheduleReport(semester, academicYear, section);
        List<String> headers = List.of("Subject", "Section", "Day", "Time", "Room",
                "Instructor", "Status", "Enrolled");
        List<List<String>> rows = new ArrayList<>();
        for (ScheduleDtos.ScheduleResponse row : report.rows()) {
            rows.add(List.of(
                    safe(row.subjectCode()),
                    safe(row.section()),
                    safe(row.dayOfWeek()),
                    row.startTime() + " - " + row.endTime(),
                    safe(row.roomCode()),
                    safe(row.instructorName()),
                    safe(row.status()),
                    String.valueOf(row.enrolledCount())
            ));
        }
        byte[] pdf = pdf("Class Schedule Report",
                "Semester: " + safe(semester) + "    Academic Year: " + safe(academicYear)
                        + "    Section: " + safe(section),
                headers, rows);
        return new ExportFile("campuslink-schedules-" + LocalDateTime.now().format(STAMP) + ".pdf",
                "application/pdf", pdf);
    }

    public ExportFile academicRecordsCsv(Long studentId) {
        List<ReportDtos.AcademicRecord> records = reportService.academicRecords(studentId);
        List<String> headers = List.of("Student Number", "Student Name", "Program", "Year Level",
                "Section", "Subjects Graded", "GWA", "Passed", "Failed");
        List<List<String>> rows = new ArrayList<>();
        for (ReportDtos.AcademicRecord record : records) {
            rows.add(List.of(
                    safe(record.studentNumber()),
                    safe(record.studentName()),
                    safe(record.program()),
                    String.valueOf(record.yearLevel()),
                    safe(record.section()),
                    String.valueOf(record.subjectsGraded()),
                    decimal(record.gwa()),
                    String.valueOf(record.passed()),
                    String.valueOf(record.failed())
            ));
        }
        String csv = csv(headers, rows, "Academic Records",
                studentId == null ? "All students" : "Student ID: " + studentId);
        return new ExportFile("campuslink-academic-records-" + LocalDateTime.now().format(STAMP) + ".csv",
                "text/csv", csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public ExportFile academicRecordsPdf(Long studentId) {
        List<ReportDtos.AcademicRecord> records = reportService.academicRecords(studentId);
        List<String> headers = List.of("Student No.", "Student Name", "Program", "Year",
                "Section", "Subjects", "GWA", "Passed", "Failed");
        List<List<String>> rows = new ArrayList<>();
        for (ReportDtos.AcademicRecord record : records) {
            rows.add(List.of(
                    safe(record.studentNumber()),
                    safe(record.studentName()),
                    safe(record.program()),
                    String.valueOf(record.yearLevel()),
                    safe(record.section()),
                    String.valueOf(record.subjectsGraded()),
                    decimal(record.gwa()),
                    String.valueOf(record.passed()),
                    String.valueOf(record.failed())
            ));
        }
        byte[] pdf = pdf("Academic Records",
                studentId == null ? "All students" : "Student ID: " + studentId,
                headers, rows);
        return new ExportFile("campuslink-academic-records-" + LocalDateTime.now().format(STAMP) + ".pdf",
                "application/pdf", pdf);
    }

    private String csv(List<String> headers, List<List<String>> rows, String title, String subtitle) {
        StringBuilder builder = new StringBuilder();
        builder.append(csvLine(List.of("CampusLink - Integrated Student and Campus Management System")));
        builder.append(csvLine(List.of(title)));
        builder.append(csvLine(List.of(subtitle)));
        builder.append(csvLine(List.of("Generated", LocalDateTime.now().format(DISPLAY))));
        builder.append('\n');
        builder.append(csvLine(headers));
        for (List<String> row : rows) {
            builder.append(csvLine(row));
        }
        return builder.toString();
    }

    private String csvLine(List<String> values) {
        List<String> escaped = new ArrayList<>();
        for (String value : values) {
            String text = value == null ? "" : value;
            escaped.add('"' + text.replace("\"", "\"\"") + '"');
        }
        return String.join(",", escaped) + "\r\n";
    }

    private byte[] pdf(String title, String subtitle, List<String> headers, List<List<String>> rows) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 28, 28, 32, 32);
        try {
            PdfWriter.getInstance(document, output);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 9);
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8);
            Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 8);

            Paragraph heading = new Paragraph("CampusLink", titleFont);
            heading.setAlignment(Element.ALIGN_CENTER);
            document.add(heading);

            Paragraph documentTitle = new Paragraph(title,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13));
            documentTitle.setAlignment(Element.ALIGN_CENTER);
            documentTitle.setSpacingAfter(4);
            document.add(documentTitle);

            Paragraph meta = new Paragraph(subtitle + "\nGenerated: "
                    + LocalDateTime.now().format(DISPLAY), subtitleFont);
            meta.setAlignment(Element.ALIGN_CENTER);
            meta.setSpacingAfter(14);
            document.add(meta);

            PdfPTable table = new PdfPTable(headers.size());
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            for (String header : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(header, headFont));
                cell.setPadding(5);
                cell.setBackgroundColor(new java.awt.Color(235, 239, 245));
                table.addCell(cell);
            }
            for (List<String> row : rows) {
                for (String value : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(value == null ? "" : value, bodyFont));
                    cell.setPadding(4);
                    table.addCell(cell);
                }
            }
            if (rows.isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("No records matched the selected filters.", bodyFont));
                empty.setColspan(headers.size());
                empty.setPadding(8);
                table.addCell(empty);
            }
            document.add(table);

            Paragraph footer = new Paragraph("CampusLink confidential report - generated from live database records.",
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8));
            footer.setSpacingBefore(12);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);
            document.close();
            return output.toByteArray();
        } catch (Exception ex) {
            if (document.isOpen()) {
                document.close();
            }
            throw new IllegalStateException("Unable to generate PDF report.", ex);
        }
    }

    private String range(LocalDate from, LocalDate to) {
        String start = from == null ? "Beginning" : from.format(DateTimeFormatter.ISO_DATE);
        String end = to == null ? "Today" : to.format(DateTimeFormatter.ISO_DATE);
        return start + " to " + end;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String decimal(BigDecimal value) {
        return value == null ? "" : value.toPlainString();
    }

    public record ExportFile(String filename, String contentType, byte[] content) {
    }
}
