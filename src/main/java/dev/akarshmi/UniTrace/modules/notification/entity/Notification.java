package dev.akarshmi.UniTrace.modules.notification.entity;

import java.time.Instant;
import java.util.UUID;

import dev.akarshmi.UniTrace.modules.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "notifications", uniqueConstraints = @UniqueConstraint(
        name = "uk_notification_event_recipient", columnNames = {"event_key", "recipient_id"}))
@Getter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType type;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(name = "link", nullable = false, length = 255)
    private String link;

    @Column(name = "event_key", nullable = false, length = 255)
    private String eventKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    public Notification(User recipient, NotificationType type, String title, String message,
                        UUID referenceId, String link, String eventKey, Instant createdAt) {
        this.recipient = recipient;
        this.type = type;
        this.title = title;
        this.message = message;
        this.referenceId = referenceId;
        this.link = link;
        this.eventKey = eventKey;
        this.createdAt = createdAt;
    }

    public boolean isRead() {
        return readAt != null;
    }

    public void markRead(Instant at) {
        readAt = at;
    }
}
