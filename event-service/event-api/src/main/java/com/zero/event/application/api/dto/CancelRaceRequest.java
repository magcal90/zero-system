package com.zero.event.application.api.dto;

import com.zero.event.application.port.in.command.CancelRaceCommand;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record CancelRaceRequest(
        String reason,
        @NotNull Instant occurredAt,
        String correlationId,
        String causationId) {

    public CancelRaceCommand toCommand(UUID raceId) {
        return new CancelRaceCommand(
                raceId,
                reason,
                occurredAt,
                correlationId,
                causationId
        );
    }
}
