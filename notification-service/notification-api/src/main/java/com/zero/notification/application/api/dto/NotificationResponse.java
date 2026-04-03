package com.zero.notification.application.api.dto;

import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import com.zero.notification.domain.model.NotificationStatus;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(UUID notificationId,
                                   UUID workflowId,
                                   NotificationChannel channel,
                                   String recipient,
                                   String message,
                                   NotificationStatus status,
                                   Instant createdAt,
                                   Instant updatedAt,
                                   Instant dispatchedAt,
                                   String failureReason) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.notificationId(),
                notification.workflowId(),
                notification.channel(),
                notification.recipient(),
                notification.message(),
                notification.status(),
                notification.createdAt(),
                notification.updatedAt(),
                notification.dispatchedAt(),
                notification.failureReason()
        );
    }
}
