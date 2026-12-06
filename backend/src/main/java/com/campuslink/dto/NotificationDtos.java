package com.campuslink.dto;

import com.campuslink.entity.Notification;

import java.time.LocalDateTime;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(
            Long id,
            String title,
            String message,
            String type,
            String referenceType,
            Long referenceId,
            boolean read,
            LocalDateTime readAt,
            LocalDateTime createdAt
    ) {
        public static NotificationResponse from(Notification notification) {
            return new NotificationResponse(
                    notification.getId(),
                    notification.getTitle(),
                    notification.getMessage(),
                    notification.getType(),
                    notification.getReferenceType(),
                    notification.getReferenceId(),
                    notification.isRead(),
                    notification.getReadAt(),
                    notification.getCreatedAt()
            );
        }
    }

    public record UnreadCountResponse(long unread) {
    }
}
