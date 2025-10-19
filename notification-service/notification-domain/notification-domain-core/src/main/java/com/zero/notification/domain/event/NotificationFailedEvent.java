package com.zero.notification.domain.event;

import com.zero.notification.domain.model.NotificationChannel;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record NotificationFailedEvent(UUID eventId,
                                      UUID notificationId,
                                      NotificationChannel channel,
                                      String reason,
                                      Instant occurredAt) implements NotificationDomainEvent {
    public NotificationFailedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        notificationId = Objects.requireNonNull(notificationId, "notificationId must not be null");
        channel = Objects.requireNonNull(channel, "channel must not be null");
        reason = Objects.requireNonNull(reason, "reason must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
