package com.campuslink.controller;

import com.campuslink.dto.EnrollmentDtos;
import com.campuslink.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN','INSTRUCTOR')")
    public List<EnrollmentDtos.EnrollmentResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long scheduleId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String status) {
        return enrollmentService.list(q, scheduleId, studentId, status);
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<EnrollmentDtos.EnrollmentResponse> myEnrollments() {
        return enrollmentService.myEnrollments();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentDtos.EnrollmentResponse create(
            @Valid @RequestBody EnrollmentDtos.EnrollmentRequest request) {
        return enrollmentService.create(request);
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentDtos.BulkEnrollmentResponse createBulk(
            @Valid @RequestBody EnrollmentDtos.BulkEnrollmentRequest request) {
        return enrollmentService.createBulk(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public EnrollmentDtos.EnrollmentResponse update(
            @PathVariable Long id,
            @Valid @RequestBody EnrollmentDtos.EnrollmentRequest request) {
        return enrollmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        enrollmentService.delete(id);
        return Map.of("message", "Enrollment was removed.");
    }
}
