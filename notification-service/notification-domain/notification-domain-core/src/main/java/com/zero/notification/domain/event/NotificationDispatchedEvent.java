package com.zero.notification.domain.event;

import com.zero.notification.domain.model.NotificationChannel;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record NotificationDispatchedEvent(UUID eventId,
                                          UUID notificationId,
                                          NotificationChannel channel,
                                          String recipient,
                                          Instant occurredAt) implements NotificationDomainEvent {
    public NotificationDispatchedEvent {
        eventId = Objects.requireNonNull(eventId, "eventId must not be null");
        notificationId = Objects.requireNonNull(notificationId, "notificationId must not be null");
        channel = Objects.requireNonNull(channel, "channel must not be null");
        occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }
}
