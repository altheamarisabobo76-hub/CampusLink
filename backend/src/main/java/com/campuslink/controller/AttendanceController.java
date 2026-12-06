package com.campuslink.controller;

import com.campuslink.dto.AttendanceDtos;
import com.campuslink.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping
    public List<AttendanceDtos.AttendanceResponse> list(
            @RequestParam(required = false) Long scheduleId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String status) {
        return attendanceService.list(scheduleId, studentId, from, to, status);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<AttendanceDtos.AttendanceResponse> myAttendance() {
        return attendanceService.myAttendance();
    }

    @GetMapping("/summary")
    public AttendanceDtos.AttendanceSummaryResponse summary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Long scheduleId) {
        return attendanceService.summary(from, to, scheduleId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceDtos.AttendanceResponse record(
            @Valid @RequestBody AttendanceDtos.AttendanceRequest request) {
        return attendanceService.record(request);
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public List<AttendanceDtos.AttendanceResponse> bulkRecord(
            @Valid @RequestBody AttendanceDtos.BulkAttendanceRequest request) {
        return attendanceService.bulkRecord(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    public AttendanceDtos.AttendanceResponse update(
            @PathVariable Long id,
            @Valid @RequestBody AttendanceDtos.AttendanceUpdateRequest request) {
        return attendanceService.update(id, request);
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        attendanceService.delete(id);
        return Map.of("message", "Attendance record was deleted.");
    }
}
