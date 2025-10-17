package com.zero.notification.application.port.in.command;

import com.zero.notification.domain.model.NotificationChannel;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ScheduleNotificationCommand(UUID workflowId,
                                          NotificationChannel channel,
                                          String recipient,
                                          String message,
                                          Instant occurredAt) {
    public ScheduleNotificationCommand {
        workflowId = Objects.requireNonNull(workflowId, "workflowId must not be null");
        channel = Objects.requireNonNull(channel, "channel must not be null");
        recipient = Objects.requireNonNull(recipient, "recipient must not be null");
        message = Objects.requireNonNull(message, "message must not be null");
        occurredAt = occurredAt == null ? Instant.now() : occurredAt;
    }
}
