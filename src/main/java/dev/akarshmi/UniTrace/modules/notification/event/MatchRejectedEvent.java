package dev.akarshmi.UniTrace.modules.notification.event;

import java.util.UUID;

public record MatchRejectedEvent(UUID matchId, UUID lostOwnerId, UUID lostItemId) {
}
