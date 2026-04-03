package com.zero.event.application.api.dto;

import com.zero.event.application.port.in.command.PublishRaceResultCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record PublishRaceResultRequest(
        @NotBlank String officialOutcome,
        Instant publishedAt,
        String sourceSystem,
        String remarks,
        String correlationId,
        String causationId) {

    public PublishRaceResultCommand toCommand(UUID raceId) {
        return new PublishRaceResultCommand(
                raceId,
                officialOutcome,
                publishedAt,
                sourceSystem,
                remarks,
                correlationId,
                causationId
        );
    }
}
