package com.campuslink.dto;

import com.campuslink.entity.ActivityLog;

import java.time.LocalDateTime;

public final class ActivityDtos {

    private ActivityDtos() {
    }

    public record ActivityResponse(
            Long id,
            Long userId,
            String username,
            String fullName,
            String action,
            String entityType,
            Long entityId,
            String description,
            String ipAddress,
            String userAgent,
            LocalDateTime createdAt
    ) {
        public static ActivityResponse from(ActivityLog log) {
            return new ActivityResponse(
                    log.getId(),
                    log.getUser() != null ? log.getUser().getId() : null,
                    log.getUser() != null ? log.getUser().getUsername() : "system",
                    log.getUser() != null ? log.getUser().getFullName() : "System",
                    log.getAction(),
                    log.getEntityType(),
                    log.getEntityId(),
                    log.getDescription(),
                    log.getIpAddress(),
                    log.getUserAgent(),
                    log.getCreatedAt()
            );
        }
    }
}
