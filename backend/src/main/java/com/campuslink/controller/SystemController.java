package com.campuslink.controller;

import com.campuslink.repository.EventLogRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final EventLogRepository eventLogRepository;

    public SystemController(EventLogRepository eventLogRepository) {
        this.eventLogRepository = eventLogRepository;
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public Map<String, Object> summary() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("generatedAt", LocalDateTime.now().toString());
        body.put("totalEvents", eventLogRepository.count());
        body.put("pendingEvents", eventLogRepository.countByStatus(
                com.campuslink.entity.EventLog.Status.PENDING));
        body.put("failedEvents", eventLogRepository.countByStatus(
                com.campuslink.entity.EventLog.Status.FAILED));
        return body;
    }
}
