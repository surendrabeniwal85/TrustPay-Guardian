package com.trustpay.guardian.notification.dto;

import com.trustpay.guardian.notification.Notification;
import com.trustpay.guardian.notification.NotificationType;

import java.time.Instant;

/**
 * Outbound DTO for user notifications, avoiding lazy-loaded User proxy serialization.
 */
public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        Instant readAt,
        Instant createdAt
) {
    public static NotificationResponse fromEntity(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }
}

