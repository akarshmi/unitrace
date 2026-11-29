package dev.akarshmi.UniTrace.modules.notification.event;

import java.time.Instant;
import java.util.UUID;

public record ItemReceivedEvent(UUID itemId, UUID finderId, String itemTitle, Instant receivedAt) {
}
