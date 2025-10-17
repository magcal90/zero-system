package com.zero.notification.domain.model;

import com.zero.notification.domain.event.NotificationDispatchedEvent;
import com.zero.notification.domain.event.NotificationFailedEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationTest {

    @Test
    void markDispatchedEmitsEvent() {
        Notification notification = Notification.schedule(UUID.randomUUID(), NotificationChannel.EMAIL, "user@example.com", "Workflow complete", Instant.now());
        notification.markDispatched(Instant.parse("2025-02-01T03:00:00Z"));
        assertThat(notification.status()).isEqualTo(NotificationStatus.DISPATCHED);
        assertThat(notification.pullDomainEvents()).first().isInstanceOf(NotificationDispatchedEvent.class);
    }

    @Test
    void markFailedEmitsEvent() {
        Notification notification = Notification.schedule(UUID.randomUUID(), NotificationChannel.SMS, "+6512345678", "Workflow failed", Instant.now());
        notification.markFailed("SMS provider unavailable", Instant.parse("2025-02-01T03:10:00Z"));
        assertThat(notification.status()).isEqualTo(NotificationStatus.FAILED);
        assertThat(notification.pullDomainEvents()).first().isInstanceOf(NotificationFailedEvent.class);
    }
}
