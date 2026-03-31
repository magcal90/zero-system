package com.zero.notification.application.service;

import com.zero.notification.application.port.in.command.ScheduleNotificationCommand;
import com.zero.notification.application.port.output.NotificationEventPublisher;
import com.zero.notification.application.service.dispatch.NotificationDispatcher;
import com.zero.notification.domain.event.NotificationDomainEvent;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import com.zero.notification.domain.model.NotificationStatus;
import com.zero.notification.domain.spi.NotificationIdempotencyRepository;
import com.zero.notification.domain.spi.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationServiceTest {

    private InMemoryNotificationRepository repository;
    private InMemoryNotificationIdempotencyRepository idempotencyRepository;
    private RecordingPublisher publisher;
    private NotificationDispatcher dispatcher;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryNotificationRepository();
        idempotencyRepository = new InMemoryNotificationIdempotencyRepository();
        publisher = new RecordingPublisher();
        dispatcher = notification -> NotificationDispatcher.DispatchOutcome.success();
        service = new NotificationService(repository, idempotencyRepository, publisher, dispatcher);
    }

    @Test
    void scheduleAndDeliverNotification() {
        ScheduleNotificationCommand scheduleCommand = new ScheduleNotificationCommand(
                UUID.randomUUID(), NotificationChannel.EMAIL, "user@example.com", "Workflow complete", Instant.now());
        Notification notification = service.scheduleNotification(scheduleCommand);
        assertThat(repository.store).containsKey(notification.notificationId());

        Notification persisted = repository.store.get(notification.notificationId());
        assertThat(persisted.status()).isEqualTo(NotificationStatus.DISPATCHED);
        assertThat(publisher.events).isNotEmpty();
    }

    @Test
    void marksFailureWhenDispatcherFails() {
        dispatcher = notification -> NotificationDispatcher.DispatchOutcome.failure("dispatcher offline");
        service = new NotificationService(repository, idempotencyRepository, publisher, dispatcher);

        ScheduleNotificationCommand command = new ScheduleNotificationCommand(
                UUID.randomUUID(), NotificationChannel.SMS, "+6512345678", "Workflow failed", Instant.now());

        Notification notification = service.scheduleNotification(command);
        Notification persisted = repository.store.get(notification.notificationId());
        assertThat(persisted.status()).isEqualTo(NotificationStatus.FAILED);
        assertThat(publisher.events).isNotEmpty();
    }

    @Test
    void manualMarkDeliveredPublishesEvent() {
        ScheduleNotificationCommand command = new ScheduleNotificationCommand(
                UUID.randomUUID(), NotificationChannel.WEBHOOK, "https://hooks.example", "Ping", Instant.now());
        Notification notification = service.scheduleNotification(command);
        publisher.events.clear();

        service.markDelivered(notification.notificationId(), Instant.now());
        Notification persisted = repository.store.get(notification.notificationId());
        assertThat(persisted.status()).isEqualTo(NotificationStatus.DISPATCHED);
        assertThat(publisher.events).isNotEmpty();
    }

    private static final class InMemoryNotificationRepository implements NotificationRepository {
        private final Map<UUID, Notification> store = new HashMap<>();

        @Override
        public Notification save(Notification notification) {
            store.put(notification.notificationId(), notification);
            return notification;
        }

        @Override
        public Optional<Notification> findById(UUID notificationId) {
            return Optional.ofNullable(store.get(notificationId));
        }

        @Override
        public List<Notification> findByStatus(NotificationStatus status) {
            return store.values().stream().filter(notification -> notification.status() == status).toList();
        }
    }

    private static final class RecordingPublisher implements NotificationEventPublisher {
        private final List<NotificationDomainEvent> events = new ArrayList<>();

        @Override
        public void publishAll(List<NotificationDomainEvent> events) {
            this.events.addAll(events);
        }
    }

    private static final class InMemoryNotificationIdempotencyRepository implements NotificationIdempotencyRepository {

        private final Map<String, IdempotencyRecord> store = new HashMap<>();

        @Override
        public boolean recordFirstTrigger(String eventId, NotificationChannel channel, String recipient, Instant observedAt) {
            Instant timestamp = observedAt == null ? Instant.now() : observedAt;
            String key = eventId + "|" + channel + "|" + recipient;
            IdempotencyRecord existing = store.get(key);
            if (existing == null) {
                store.put(key, new IdempotencyRecord(eventId, channel, recipient, timestamp, timestamp, 0));
                return true;
            }
            store.put(key, new IdempotencyRecord(eventId, channel, recipient, existing.firstSeenAt(), timestamp, existing.duplicateCount() + 1));
            return false;
        }

        @Override
        public Optional<IdempotencyRecord> findByKey(String eventId, NotificationChannel channel, String recipient) {
            return Optional.ofNullable(store.get(eventId + "|" + channel + "|" + recipient));
        }
    }
}
