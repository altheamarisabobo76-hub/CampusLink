package com.campuslink.controller;

import com.campuslink.dto.SettingsDtos;
import com.campuslink.service.IntegrationService;
import com.campuslink.service.SettingsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {

    private final SettingsService settingsService;
    private final IntegrationService integrationService;

    public PublicController(SettingsService settingsService, IntegrationService integrationService) {
        this.settingsService = settingsService;
        this.integrationService = integrationService;
    }

    @GetMapping("/settings")
    public SettingsDtos.PublicSettings settings() {
        return settingsService.getPublicSettings();
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("application", "CampusLink");
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("databaseConnected", integrationService.status().databaseConnected());
        return body;
    }
}
