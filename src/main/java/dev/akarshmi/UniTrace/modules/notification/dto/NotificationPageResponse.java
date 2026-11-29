package dev.akarshmi.UniTrace.modules.notification.dto;

import org.springframework.data.domain.Page;

public record NotificationPageResponse(
        Page<NotificationResponse> notifications,
        long unreadCount) {
}
