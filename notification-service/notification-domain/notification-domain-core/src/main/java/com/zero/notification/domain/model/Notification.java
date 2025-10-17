package com.zero.notification.domain.model;

import com.zero.notification.domain.event.NotificationDispatchedEvent;
import com.zero.notification.domain.event.NotificationDomainEvent;
import com.zero.notification.domain.event.NotificationFailedEvent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class Notification {

    private final UUID notificationId;
    private final UUID workflowId;
    private final NotificationChannel channel;
    private final String recipient;
    private final String message;
    private NotificationStatus status;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant dispatchedAt;
    private String failureReason;

    private final List<NotificationDomainEvent> domainEvents = new ArrayList<>();

    private Notification(UUID notificationId,
                         UUID workflowId,
                         NotificationChannel channel,
                         String recipient,
                         String message,
                         NotificationStatus status,
                         Instant createdAt,
                         Instant updatedAt) {
        this.notificationId = Objects.requireNonNull(notificationId, "notificationId must not be null");
        this.workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        this.channel = Objects.requireNonNull(channel, "channel must not be null");
        this.recipient = Objects.requireNonNull(recipient, "recipient must not be null");
        this.message = Objects.requireNonNull(message, "message must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static Notification schedule(UUID workflowId,
                                        NotificationChannel channel,
                                        String recipient,
                                        String message,
                                        Instant scheduledAt) {
        Notification notification = new Notification(UUID.randomUUID(), workflowId, channel, recipient, message,
                NotificationStatus.PENDING, scheduledAt, scheduledAt);
        return notification;
    }

    public UUID notificationId() {
        return notificationId;
    }

    public UUID workflowId() {
        return workflowId;
    }

    public NotificationChannel channel() {
        return channel;
    }

    public String recipient() {
        return recipient;
    }

    public String message() {
        return message;
    }

    public NotificationStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public Instant dispatchedAt() {
        return dispatchedAt;
    }

    public String failureReason() {
        return failureReason;
    }

    public void markDispatched(Instant dispatchedAt) {
        this.status = NotificationStatus.DISPATCHED;
        this.dispatchedAt = Objects.requireNonNull(dispatchedAt, "dispatchedAt must not be null");
        this.updatedAt = dispatchedAt;
        domainEvents.add(new NotificationDispatchedEvent(UUID.randomUUID(), notificationId, channel, recipient, dispatchedAt));
    }

    public void markFailed(String reason, Instant occurredAt) {
        this.status = NotificationStatus.FAILED;
        this.failureReason = Objects.requireNonNull(reason, "reason must not be null");
        this.updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        domainEvents.add(new NotificationFailedEvent(UUID.randomUUID(), notificationId, channel, reason, occurredAt));
    }

    public List<NotificationDomainEvent> pullDomainEvents() {
        if (domainEvents.isEmpty()) {
            return List.of();
        }
        List<NotificationDomainEvent> snapshot = Collections.unmodifiableList(new ArrayList<>(domainEvents));
        domainEvents.clear();
        return snapshot;
    }

    public static Notification restore(UUID notificationId,
                                        UUID workflowId,
                                        NotificationChannel channel,
                                        String recipient,
                                        String message,
                                        NotificationStatus status,
                                        Instant createdAt,
                                        Instant updatedAt,
                                        Instant dispatchedAt,
                                        String failureReason) {
        Notification notification = new Notification(notificationId, workflowId, channel, recipient, message, status, createdAt, updatedAt);
        notification.dispatchedAt = dispatchedAt;
        notification.failureReason = failureReason;
        return notification;
    }
}
