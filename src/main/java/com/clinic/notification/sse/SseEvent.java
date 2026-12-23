package com.clinic.notification.sse;

import java.time.Instant;
import java.util.UUID;

public record SseEvent(
        UUID eventId,
        SseEventType type,
        UUID resourceId,
        Instant occurredAt
) {
}
