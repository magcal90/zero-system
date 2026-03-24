package com.zero.notification.domain.spi;

import com.zero.notification.domain.model.NotificationChannel;

import java.time.Instant;
import java.util.Optional;

public interface NotificationIdempotencyRepository {

    boolean recordFirstTrigger(String eventId, NotificationChannel channel, String recipient, Instant observedAt);

    Optional<IdempotencyRecord> findByKey(String eventId, NotificationChannel channel, String recipient);

    record IdempotencyRecord(String eventId,
                             NotificationChannel channel,
                             String recipient,
                             Instant firstSeenAt,
                             Instant lastSeenAt,
                             int duplicateCount) {
    }
}
