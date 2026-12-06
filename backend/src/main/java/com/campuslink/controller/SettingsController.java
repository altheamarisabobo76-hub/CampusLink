package com.campuslink.controller;

import com.campuslink.dto.SettingsDtos;
import com.campuslink.service.SettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/settings")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','SYSTEM_ADMIN')")
    public List<SettingsDtos.SettingResponse> all() {
        return settingsService.getAll();
    }

    @PutMapping
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public SettingsDtos.SettingResponse update(@Valid @RequestBody SettingsDtos.SettingUpdateRequest request) {
        return settingsService.update(request);
    }

    @PutMapping("/bulk")
    @PreAuthorize("hasRole('SYSTEM_ADMIN')")
    public List<SettingsDtos.SettingResponse> updateBulk(
            @Valid @RequestBody SettingsDtos.BulkSettingsRequest request) {
        return settingsService.updateBulk(request);
    }
}
