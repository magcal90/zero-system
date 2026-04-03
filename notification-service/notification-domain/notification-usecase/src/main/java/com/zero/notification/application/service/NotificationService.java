package com.zero.notification.application.service;

import com.zero.notification.application.port.in.command.ScheduleNotificationCommand;
import com.zero.notification.application.port.output.NotificationEventPublisher;
import com.zero.notification.application.service.dispatch.NotificationDispatcher;
import com.zero.notification.domain.event.NotificationDomainEvent;
import com.zero.notification.domain.model.NotificationChannel;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationStatus;
import com.zero.notification.domain.spi.NotificationIdempotencyRepository;
import com.zero.notification.domain.spi.NotificationRepository;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationIdempotencyRepository idempotencyRepository;
    private final NotificationEventPublisher eventPublisher;
    private final NotificationDispatcher notificationDispatcher;

    public NotificationService(NotificationRepository notificationRepository,
                               NotificationIdempotencyRepository idempotencyRepository,
                               NotificationEventPublisher eventPublisher,
                               NotificationDispatcher notificationDispatcher) {
        this.notificationRepository = Objects.requireNonNull(notificationRepository, "notificationRepository must not be null");
        this.idempotencyRepository = Objects.requireNonNull(idempotencyRepository, "idempotencyRepository must not be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher must not be null");
        this.notificationDispatcher = Objects.requireNonNull(notificationDispatcher, "notificationDispatcher must not be null");
    }

    public boolean recordFirstTrigger(String eventId,
                                      NotificationChannel channel,
                                      String recipient,
                                      Instant occurredAt) {
        return idempotencyRepository.recordFirstTrigger(eventId, channel, recipient, occurredAt);
    }

    public Optional<NotificationIdempotencyRepository.IdempotencyRecord> findTriggerRecord(String eventId,
                                                                                            NotificationChannel channel,
                                                                                            String recipient) {
        return idempotencyRepository.findByKey(eventId, channel, recipient);
    }

    public Notification scheduleNotification(ScheduleNotificationCommand command) {
        Notification notification = Notification.schedule(
                command.workflowId(),
                command.channel(),
                command.recipient(),
                command.message(),
                command.occurredAt());
        notificationRepository.save(notification);

        NotificationDispatcher.DispatchOutcome outcome = notificationDispatcher.dispatch(notification);
        if (outcome.successful()) {
            notification.markDispatched(command.occurredAt() == null ? Instant.now() : command.occurredAt());
        } else {
            String reason = outcome.failureReason() == null ? "Dispatch failed" : outcome.failureReason();
            notification.markFailed(reason, Instant.now());
        }
        notificationRepository.save(notification);
        dispatch(notification.pullDomainEvents());
        return notification;
    }

    public Notification markDelivered(UUID notificationId, Instant occurredAt) {
        Notification notification = load(notificationId);
        notification.markDispatched(occurredAt == null ? Instant.now() : occurredAt);
        notificationRepository.save(notification);
        dispatch(notification.pullDomainEvents());
        return notification;
    }

    public Notification markFailed(UUID notificationId, String reason, Instant occurredAt) {
        Notification notification = load(notificationId);
        notification.markFailed(reason, occurredAt == null ? Instant.now() : occurredAt);
        notificationRepository.save(notification);
        dispatch(notification.pullDomainEvents());
        return notification;
    }

    public List<Notification> listByStatus(NotificationStatus status) {
        return notificationRepository.findByStatus(status);
    }

    public Notification getNotification(UUID notificationId) {
        return load(notificationId);
    }

    private Notification load(UUID notificationId) {
        return notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification %s not found".formatted(notificationId)));
    }

    private void dispatch(List<NotificationDomainEvent> events) {
        if (!events.isEmpty()) {
            eventPublisher.publishAll(events);
        }
    }
}
