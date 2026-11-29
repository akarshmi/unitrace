package dev.akarshmi.UniTrace.modules.notification.event;

import java.util.UUID;

public record HandoverCompletedEvent(UUID matchId, UUID lostOwnerId, UUID foundOwnerId) {
}
