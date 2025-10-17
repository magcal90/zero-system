package com.zero.event.application.api.dto;

import com.zero.event.application.port.in.command.CreateRaceCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CreateRaceRequest(
        UUID raceId,
        @NotNull UUID meetingId,
        @Positive int raceNumber,
        @NotNull OffsetDateTime scheduledStartTime,
        String meetingName,
        String venue,
        @Valid List<PoolDto> pools,
        Instant createdAt,
        String correlationId,
        String causationId) {

    public CreateRaceCommand toCommand() {
        List<CreateRaceCommand.PoolDefinition> poolDefinitions = pools == null
                ? List.of()
                : pools.stream()
                .map(PoolDto::toDefinition)
                .toList();
        return new CreateRaceCommand(
                raceId,
                meetingId,
                raceNumber,
                scheduledStartTime,
                meetingName,
                venue,
                poolDefinitions,
                createdAt,
                correlationId,
                causationId
        );
    }

    public record PoolDto(@NotNull UUID poolId, @NotBlank String poolCode) {
        CreateRaceCommand.PoolDefinition toDefinition() {
            return new CreateRaceCommand.PoolDefinition(poolId, poolCode);
        }
    }
}
