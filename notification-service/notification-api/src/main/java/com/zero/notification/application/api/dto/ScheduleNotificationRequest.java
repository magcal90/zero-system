package com.zero.notification.application.api.dto;

import com.zero.notification.application.port.in.command.ScheduleNotificationCommand;
import com.zero.notification.domain.model.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record ScheduleNotificationRequest(@NotNull UUID workflowId,
                                          @NotNull NotificationChannel channel,
                                          @NotBlank String recipient,
                                          @NotBlank String message,
                                          Instant occurredAt) {
    public ScheduleNotificationCommand toCommand() {
        return new ScheduleNotificationCommand(workflowId, channel, recipient, message, occurredAt);
    }
}
