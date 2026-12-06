package com.campuslink.controller;

import com.campuslink.dto.IntegrationDtos;
import com.campuslink.service.IntegrationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/integration")
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
public class IntegrationController {

    private final IntegrationService integrationService;

    public IntegrationController(IntegrationService integrationService) {
        this.integrationService = integrationService;
    }

    @GetMapping("/status")
    public IntegrationDtos.IntegrationStatus status() {
        return integrationService.status();
    }

    @GetMapping("/events")
    public List<IntegrationDtos.EventLogResponse> events(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "100") int limit) {
        return integrationService.events(q, status, limit);
    }

    @GetMapping("/events/{id}")
    public IntegrationDtos.EventLogDetail eventDetail(@PathVariable Long id) {
        return integrationService.eventDetail(id);
    }

    @PostMapping("/events/{id}/retry")
    public IntegrationDtos.RetryResponse retry(@PathVariable Long id) {
        return integrationService.retry(id);
    }

    @GetMapping("/system-info")
    public IntegrationDtos.SystemInfo systemInfo() {
        return integrationService.systemInfo();
    }
}
