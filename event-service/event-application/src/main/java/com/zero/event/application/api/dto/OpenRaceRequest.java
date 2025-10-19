package com.zero.event.application.api.dto;

import com.zero.event.application.port.in.command.OpenRaceCommand;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record OpenRaceRequest(
        @NotNull Instant occurredAt,
        String correlationId,
        String causationId) {

    public OpenRaceCommand toCommand(java.util.UUID raceId) {
        return new OpenRaceCommand(raceId, occurredAt, correlationId, causationId);
    }
}
