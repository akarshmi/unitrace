package dev.akarshmi.UniTrace.modules.notification.dto;

import java.time.Instant;
import java.util.UUID;

import dev.akarshmi.UniTrace.modules.notification.entity.Notification;
import dev.akarshmi.UniTrace.modules.notification.entity.NotificationType;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        String title,
        String message,
        UUID referenceId,
        String link,
        boolean read,
        Instant createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getReferenceId(),
                notification.getLink(),
                notification.isRead(),
                notification.getCreatedAt());
    }
}
