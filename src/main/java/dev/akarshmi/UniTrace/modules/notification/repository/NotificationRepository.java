package dev.akarshmi.UniTrace.modules.notification.repository;

import java.util.UUID;
import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import dev.akarshmi.UniTrace.modules.notification.entity.Notification;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Page<Notification> findByRecipient_IdOrderByCreatedAtDesc(UUID recipientId, Pageable pageable);
    long countByRecipient_IdAndReadAtIsNull(UUID recipientId);
    boolean existsByEventKeyAndRecipient_Id(String eventKey, UUID recipientId);

    @Modifying
    @Query(value = """
            INSERT INTO notifications
                (id, recipient_id, type, title, message, reference_id, link, event_key, created_at)
            VALUES
                (gen_random_uuid(), :recipientId, :type, :title, :message, :referenceId, :link, :eventKey, :createdAt)
            ON CONFLICT (event_key, recipient_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("recipientId") UUID recipientId,
                       @Param("type") String type,
                       @Param("title") String title,
                       @Param("message") String message,
                       @Param("referenceId") UUID referenceId,
                       @Param("link") String link,
                       @Param("eventKey") String eventKey,
                       @Param("createdAt") Instant createdAt);
}
