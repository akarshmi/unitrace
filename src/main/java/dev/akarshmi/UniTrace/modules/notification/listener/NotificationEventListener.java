package dev.akarshmi.UniTrace.modules.notification.listener;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import dev.akarshmi.UniTrace.modules.matching.event.MatchApprovedEvent;
import dev.akarshmi.UniTrace.modules.configs.DeskProperties;
import dev.akarshmi.UniTrace.modules.notification.entity.NotificationType;
import dev.akarshmi.UniTrace.modules.notification.event.HandoverCompletedEvent;
import dev.akarshmi.UniTrace.modules.notification.event.ItemReceivedEvent;
import dev.akarshmi.UniTrace.modules.notification.event.MatchRejectedEvent;
import dev.akarshmi.UniTrace.modules.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notifications;
    private final DeskProperties desk;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onItemReceived(ItemReceivedEvent event) {
        log.info("Processing item-received notification event: itemId={}, recipientId={}",
                event.itemId(), event.finderId());
        notifications.createIfAbsent(event.finderId(), NotificationType.SUBMISSION_RECEIVED,
                "Found item received",
                "Your reported found item \"" + event.itemTitle() + "\" was physically received by the campus security desk at "
                        + format(event.receivedAt()) + ".",
                event.itemId(), "/app/items/" + event.itemId(), "ITEM_RECEIVED:" + event.itemId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMatchApproved(MatchApprovedEvent event) {
        log.info("Processing match-approved notification event: matchId={}, ownerId={}, reissued={}",
                event.matchId(), event.lostOwnerId(), event.reissued());
        notifications.createIfAbsent(event.lostOwnerId(), NotificationType.MATCH_APPROVED,
                "Potential match approved",
                "A match has been approved for lost item " + event.lostItemId()
                        + ". Follow the collection instructions in your UniTrace account.",
                event.matchId(), "/app/matches", "MATCH_APPROVED:" + event.matchId());
        notifications.createIfAbsent(event.lostOwnerId(), NotificationType.COLLECTION_READY,
                "Collection authorization updated",
                "Your collection authorization is ready or has been updated. Open UniTrace to view your collection instructions. Key expiry: "
                        + format(event.keyExpiresAt()) + ".",
                event.matchId(), "/app/matches",
                (event.reissued() ? "MATCH_REISSUED:" : "MATCH_KEY_ISSUED:") + event.matchId() + ":" + event.keyExpiresAt());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMatchRejected(MatchRejectedEvent event) {
        log.info("Processing match-rejected notification event: matchId={}, recipientId={}",
                event.matchId(), event.lostOwnerId());
        notifications.createIfAbsent(event.lostOwnerId(), NotificationType.MATCH_REJECTED,
                "Match review update",
                "The proposed match for your lost item was not approved.",
                event.matchId(), "/app/matches", "MATCH_REJECTED:" + event.matchId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onHandoverCompleted(HandoverCompletedEvent event) {
        log.info("Processing handover-completed notification event: matchId={}, ownerId={}, finderId={}",
                event.matchId(), event.lostOwnerId(), event.foundOwnerId());
        notifications.createIfAbsent(event.lostOwnerId(), NotificationType.HANDOVER_COMPLETED,
                "Item returned successfully",
                "Your item has been successfully handed over by the campus security desk.",
                event.matchId(), "/app/matches", "HANDOVER_COMPLETED:OWNER:" + event.matchId());
        notifications.createIfAbsent(event.foundOwnerId(), NotificationType.HANDOVER_COMPLETED,
                "Found item returned",
                "The item you reported has been successfully returned to its owner.",
                event.matchId(), "/app/matches", "HANDOVER_COMPLETED:FINDER:" + event.matchId());
    }

    private String format(java.time.Instant instant) {
        return instant == null ? "not available" : DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
                .withZone(desk.zoneId()).format(instant);
    }
}
