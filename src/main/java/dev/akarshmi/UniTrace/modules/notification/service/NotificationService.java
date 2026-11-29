package dev.akarshmi.UniTrace.modules.notification.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.akarshmi.UniTrace.modules.notification.dto.NotificationPageResponse;
import dev.akarshmi.UniTrace.modules.notification.dto.NotificationResponse;
import dev.akarshmi.UniTrace.modules.notification.entity.Notification;
import dev.akarshmi.UniTrace.modules.notification.entity.NotificationType;
import dev.akarshmi.UniTrace.modules.notification.repository.NotificationRepository;
import dev.akarshmi.UniTrace.modules.user.entity.User;
import dev.akarshmi.UniTrace.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifications;
    private final UserRepository users;
    private final Clock clock;

    @Transactional(readOnly = true)
    public NotificationPageResponse listForUser(String email, Pageable pageable) {
        User user = user(email);
        Page<NotificationResponse> page = notifications
                .findByRecipient_IdOrderByCreatedAtDesc(user.getId(), pageable)
                .map(NotificationResponse::from);
        return new NotificationPageResponse(page, notifications.countByRecipient_IdAndReadAtIsNull(user.getId()));
    }

    @Transactional
    public void markRead(UUID notificationId, String email) {
        Notification notification = notifications.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found."));
        if (!notification.getRecipient().getUniEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Notification does not belong to the authenticated user.");
        }
        notification.markRead(clock.instant());
    }

    @Transactional
    public void createIfAbsent(UUID recipientId, NotificationType type, String title, String message,
                               UUID referenceId, String link, String eventKey) {
        users.findById(recipientId)
                .orElseThrow(() -> new IllegalArgumentException("Notification recipient not found."));
        int inserted = notifications.insertIfAbsent(recipientId, type.name(), title, message, referenceId, link,
                eventKey, Instant.now(clock));
        log.info("Notification persistence result: eventKey={}, recipientId={}, type={}, inserted={}",
                eventKey, recipientId, type, inserted);
    }

    private User user(String email) {
        return users.findByUniEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user not found."));
    }
}
