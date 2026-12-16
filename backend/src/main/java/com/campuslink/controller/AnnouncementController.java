package com.campuslink.controller;

import com.campuslink.dto.AnnouncementDtos;
import com.campuslink.service.AnnouncementService;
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
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public List<AnnouncementDtos.AnnouncementResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String audience,
            @RequestParam(required = false) String status) {
        return announcementService.list(q, audience, status);
    }

    @GetMapping("/visible")
    public List<AnnouncementDtos.AnnouncementResponse> visible(
            @RequestParam(required = false, defaultValue = "20") Integer limit) {
        return announcementService.visible(limit);
    }

    @GetMapping("/{id}")
    public AnnouncementDtos.AnnouncementResponse get(@PathVariable Long id) {
        return announcementService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementDtos.AnnouncementResponse create(
            @Valid @RequestBody AnnouncementDtos.AnnouncementRequest request) {
        return announcementService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    public AnnouncementDtos.AnnouncementResponse update(
            @PathVariable Long id,
            @Valid @RequestBody AnnouncementDtos.AnnouncementRequest request) {
        return announcementService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN','SYSTEM_ADMIN')")
    public Map<String, String> delete(@PathVariable Long id) {
        announcementService.delete(id);
        return Map.of("message", "Announcement was deleted.");
    }
}
