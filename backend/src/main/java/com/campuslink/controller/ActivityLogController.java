package com.campuslink.controller;

import com.campuslink.dto.ActivityDtos;
import com.campuslink.service.ActivityLogService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/activity-logs")
@PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    public ActivityLogController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @GetMapping
    public List<ActivityDtos.ActivityResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String action,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false, defaultValue = "200") int limit) {
        return activityLogService.search(q, action, from, to, limit)
                .stream().map(ActivityDtos.ActivityResponse::from).toList();
    }

    @GetMapping("/recent")
    public List<ActivityDtos.ActivityResponse> recent() {
        return activityLogService.recent().stream().map(ActivityDtos.ActivityResponse::from).toList();
    }
}
