package com.campuslink.controller;

import com.campuslink.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public Object dashboard() {
        return switch (dashboardService.currentRole()) {
            case "STUDENT" -> dashboardService.studentDashboard();
            case "INSTRUCTOR" -> dashboardService.instructorDashboard();
            case "ADMIN" -> dashboardService.adminDashboard();
            case "SYSTEM_ADMIN" -> dashboardService.systemDashboard();
            default -> throw new org.springframework.security.access.AccessDeniedException(
                    "No dashboard is available for your role.");
        };
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public Object studentDashboard() {
        return dashboardService.studentDashboard();
    }

    @GetMapping("/instructor")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public Object instructorDashboard() {
        return dashboardService.instructorDashboard();
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public Object adminDashboard() {
        return dashboardService.adminDashboard();
    }

    @GetMapping("/system")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public Object systemDashboard() {
        return dashboardService.systemDashboard();
    }
}
