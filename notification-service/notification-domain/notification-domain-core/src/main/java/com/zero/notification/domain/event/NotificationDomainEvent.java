package com.zero.notification.domain.event;

import java.time.Instant;
import java.util.UUID;

public interface NotificationDomainEvent {
    UUID eventId();
    UUID notificationId();
    Instant occurredAt();
}
