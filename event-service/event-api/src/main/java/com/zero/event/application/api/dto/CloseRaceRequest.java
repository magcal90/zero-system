package com.zero.event.application.api.dto;

import com.zero.event.application.port.in.command.CloseRaceCommand;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record CloseRaceRequest(
        @NotNull Instant occurredAt,
        String correlationId,
        String causationId) {

    public CloseRaceCommand toCommand(UUID raceId) {
        return new CloseRaceCommand(raceId, occurredAt, correlationId, causationId);
    }
}
