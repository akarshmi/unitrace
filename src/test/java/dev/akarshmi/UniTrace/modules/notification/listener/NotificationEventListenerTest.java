package dev.akarshmi.UniTrace.modules.notification.listener;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import dev.akarshmi.UniTrace.modules.configs.DeskProperties;
import dev.akarshmi.UniTrace.modules.matching.event.MatchApprovedEvent;
import dev.akarshmi.UniTrace.modules.notification.entity.NotificationType;
import dev.akarshmi.UniTrace.modules.notification.event.HandoverCompletedEvent;
import dev.akarshmi.UniTrace.modules.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest {

    @Mock
    private NotificationService notifications;

    private NotificationEventListener listener;
    private UUID matchId;
    private UUID lostOwnerId;
    private UUID foundOwnerId;

    @BeforeEach
    void setUp() {
        listener = new NotificationEventListener(notifications,
                new DeskProperties("secret", Duration.ofDays(7), 3, null, "Asia/Kolkata", "17:00"));
        matchId = UUID.randomUUID();
        lostOwnerId = UUID.randomUUID();
        foundOwnerId = UUID.randomUUID();
    }

    @Test
    void approvalNotifiesOnlyTheLostItemOwner() {
        listener.onMatchApproved(new MatchApprovedEvent(
                matchId, UUID.randomUUID(), UUID.randomUUID(), lostOwnerId, foundOwnerId,
                "lost@example.test", "found@example.test", "unused-test-key",
                "Lost item", "Found item",
                Instant.parse("2026-11-10T10:00:00Z"), false));

        verify(notifications).createIfAbsent(eq(lostOwnerId), eq(NotificationType.MATCH_APPROVED),
                eq("Potential match approved"), startsWith("A match has been approved"),
                eq(matchId), eq("/app/matches"), eq("MATCH_APPROVED:" + matchId));
        verify(notifications).createIfAbsent(eq(lostOwnerId), eq(NotificationType.COLLECTION_READY),
                eq("Collection authorization updated"), startsWith("Your collection authorization"),
                eq(matchId), eq("/app/matches"), startsWith("MATCH_KEY_ISSUED:" + matchId));
        verify(notifications, never()).createIfAbsent(eq(foundOwnerId), eq(NotificationType.COLLECTION_READY),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
                eq(matchId), eq("/app/matches"), org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void completedHandoverNotifiesBothStudents() {
        listener.onHandoverCompleted(new HandoverCompletedEvent(matchId, lostOwnerId, foundOwnerId));

        verify(notifications).createIfAbsent(eq(lostOwnerId), eq(NotificationType.HANDOVER_COMPLETED),
                eq("Item returned successfully"), org.mockito.ArgumentMatchers.anyString(),
                eq(matchId), eq("/app/matches"), eq("HANDOVER_COMPLETED:OWNER:" + matchId));
        verify(notifications).createIfAbsent(eq(foundOwnerId), eq(NotificationType.HANDOVER_COMPLETED),
                eq("Found item returned"), org.mockito.ArgumentMatchers.anyString(),
                eq(matchId), eq("/app/matches"), eq("HANDOVER_COMPLETED:FINDER:" + matchId));
        verify(notifications, times(2)).createIfAbsent(
                org.mockito.ArgumentMatchers.any(), eq(NotificationType.HANDOVER_COMPLETED),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
                eq(matchId), eq("/app/matches"), org.mockito.ArgumentMatchers.anyString());
    }
}
