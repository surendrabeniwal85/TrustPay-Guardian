package com.trustpay.guardian.admin.dto;

import com.trustpay.guardian.settings.SystemSetting;

import java.time.Instant;

/**
 * Outbound DTO for platform system settings, avoiding lazy-loaded updatedBy User proxy serialization.
 */
public record SystemSettingResponse(
        Long id,
        String settingKey,
        String settingValue,
        String description,
        Instant updatedAt
) {
    public static SystemSettingResponse fromEntity(SystemSetting setting) {
        return new SystemSettingResponse(
                setting.getId(),
                setting.getSettingKey(),
                setting.getSettingValue(),
                setting.getDescription(),
                setting.getUpdatedAt()
        );
    }
}

