package com.campuslink.service;

import com.campuslink.dto.SettingsDtos;
import com.campuslink.entity.SystemSetting;
import com.campuslink.exception.ResourceNotFoundException;
import com.campuslink.repository.SystemSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SettingsService {

    private final SystemSettingRepository settingRepository;
    private final ActivityLogService activityLogService;

    public SettingsService(SystemSettingRepository settingRepository, ActivityLogService activityLogService) {
        this.settingRepository = settingRepository;
        this.activityLogService = activityLogService;
    }

    @Transactional(readOnly = true)
    public String get(String key, String defaultValue) {
        return settingRepository.findBySettingKey(key)
                .map(SystemSetting::getSettingValue)
                .filter(value -> value != null && !value.isBlank())
                .orElse(defaultValue);
    }

    @Transactional(readOnly = true)
    public boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, String.valueOf(defaultValue)));
    }

    @Transactional(readOnly = true)
    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Transactional(readOnly = true)
    public List<SettingsDtos.SettingResponse> getAll() {
        return settingRepository.findAllByOrderByCategoryAscSettingKeyAsc()
                .stream().map(SettingsDtos.SettingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public SettingsDtos.PublicSettings getPublicSettings() {
        return new SettingsDtos.PublicSettings(
                getBoolean("registration.enabled", true),
                get("academic.current_year", "2026-2027"),
                get("academic.current_semester", "First Semester"),
                get("institution.name", "CampusLink University")
        );
    }

    @Transactional
    public SettingsDtos.SettingResponse update(SettingsDtos.SettingUpdateRequest request) {
        SystemSetting setting = settingRepository.findBySettingKey(request.settingKey())
                .orElseThrow(() -> new ResourceNotFoundException("Setting not found: " + request.settingKey()));
        String oldValue = setting.getSettingValue();
        setting.setSettingValue(request.settingValue());
        settingRepository.save(setting);
        activityLogService.recordCurrent("SETTING_UPDATE", "SystemSetting", setting.getId(),
                "Updated " + setting.getSettingKey() + " from '" + oldValue + "' to '" + request.settingValue() + "'");
        return SettingsDtos.SettingResponse.from(setting);
    }

    @Transactional
    public List<SettingsDtos.SettingResponse> updateBulk(SettingsDtos.BulkSettingsRequest request) {
        List<SettingsDtos.SettingResponse> responses = request.settings().stream()
                .map(this::update)
                .toList();
        activityLogService.recordCurrent("SETTINGS_BULK_UPDATE", "SystemSetting", null,
                "Updated " + responses.size() + " system settings");
        return responses;
    }
}
