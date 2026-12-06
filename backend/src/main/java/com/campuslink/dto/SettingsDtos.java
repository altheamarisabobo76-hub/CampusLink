package com.campuslink.dto;

import com.campuslink.entity.SystemSetting;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDateTime;
import java.util.List;

public final class SettingsDtos {

    private SettingsDtos() {
    }

    public record SettingResponse(
            Long id,
            String settingKey,
            String settingValue,
            String description,
            String category,
            LocalDateTime updatedAt
    ) {
        public static SettingResponse from(SystemSetting setting) {
            return new SettingResponse(
                    setting.getId(),
                    setting.getSettingKey(),
                    setting.getSettingValue(),
                    setting.getDescription(),
                    setting.getCategory(),
                    setting.getUpdatedAt()
            );
        }
    }

    public record SettingUpdateRequest(
            @NotBlank(message = "Setting key is required") String settingKey,
            String settingValue
    ) {
    }

    public record BulkSettingsRequest(
            @NotEmpty(message = "At least one setting is required") @Valid List<SettingUpdateRequest> settings
    ) {
    }

    public record PublicSettings(
            boolean registrationEnabled,
            String academicYear,
            String semester,
            String institutionName
    ) {
    }
}
