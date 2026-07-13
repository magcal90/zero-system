package com.zero.settlement.domain.application.service.carryforward;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public record CarryForwardInstruction(String instructionId,
                                      String businessKey,
                                      String sourceDividendDeclarationId,
                                      String sourceRaceId,
                                      String sourceMeetingId,
                                      String sourceMeetingCode,
                                      Optional<String> sourceZone,
                                      Instant sourceScheduledStartTime,
                                      int sourceRaceNumber,
                                      String poolType,
                                      BigDecimal carryForwardAmount,
                                      Optional<String> targetRaceId,
                                      Optional<String> targetMeetingId,
                                      Optional<String> targetZone,
                                      String targetPoolType,
                                      CarryForwardResolutionStatus resolutionStatus,
                                      Optional<String> resolutionReason,
                                      boolean retryable,
                                      Optional<Instant> resolvedAt,
                                      Instant createdAt,
                                      Instant updatedAt,
                                      Long version) {

    public CarryForwardInstruction {
        instructionId = requireText(instructionId, "instructionId");
        businessKey = requireText(businessKey, "businessKey");
        sourceDividendDeclarationId = requireText(sourceDividendDeclarationId, "sourceDividendDeclarationId");
        sourceRaceId = requireText(sourceRaceId, "sourceRaceId");
        sourceMeetingId = requireText(sourceMeetingId, "sourceMeetingId");
        sourceMeetingCode = requireText(sourceMeetingCode, "sourceMeetingCode");
        sourceZone = sourceZone == null ? Optional.empty() : sourceZone.map(CarryForwardInstruction::normalize);
        Objects.requireNonNull(sourceScheduledStartTime, "sourceScheduledStartTime");
        if (sourceRaceNumber < 0) {
            throw new IllegalArgumentException("sourceRaceNumber must be >= 0");
        }
        poolType = requireText(poolType, "poolType").toUpperCase(Locale.ROOT);
        carryForwardAmount = carryForwardAmount == null ? BigDecimal.ZERO : carryForwardAmount;
        if (carryForwardAmount.signum() < 0) {
            throw new IllegalArgumentException("carryForwardAmount must be >= 0");
        }
        targetRaceId = targetRaceId == null ? Optional.empty() : targetRaceId;
        targetMeetingId = targetMeetingId == null ? Optional.empty() : targetMeetingId;
        targetZone = targetZone == null ? Optional.empty() : targetZone.map(CarryForwardInstruction::normalize);
        targetPoolType = requireText(targetPoolType, "targetPoolType").toUpperCase(Locale.ROOT);
        Objects.requireNonNull(resolutionStatus, "resolutionStatus");
        resolutionReason = resolutionReason == null ? Optional.empty() : resolutionReason;
        resolvedAt = resolvedAt == null ? Optional.empty() : resolvedAt;
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static CarryForwardInstruction create(String instructionId,
                                                 CarryForwardTargetRequest request,
                                                 CarryForwardTargetResolution resolution,
                                                 Instant createdAt) {
        return new CarryForwardInstruction(
                instructionId,
                request.businessKey(),
                request.sourceDividendDeclarationId(),
                request.sourceRaceId(),
                request.sourceMeetingId(),
                request.sourceMeetingName(),
                Optional.ofNullable(request.sourceZone()),
                request.sourceScheduledStartTime(),
                request.sourceRaceNumber(),
                request.poolType(),
                request.carryForwardAmount(),
                resolution.targetRaceId(),
                resolution.targetMeetingId(),
                resolution.targetZone(),
                resolution.targetPoolType(),
                resolution.status(),
                resolution.reason(),
                resolution.retryable(),
                resolution.resolvedAt(),
                createdAt,
                createdAt,
                null
        );
    }

    public CarryForwardInstruction withResolution(CarryForwardTargetResolution resolution, Instant updatedAt) {
        return new CarryForwardInstruction(
                instructionId,
                businessKey,
                sourceDividendDeclarationId,
                sourceRaceId,
                sourceMeetingId,
                sourceMeetingCode,
                sourceZone,
                sourceScheduledStartTime,
                sourceRaceNumber,
                poolType,
                carryForwardAmount,
                resolution.targetRaceId(),
                resolution.targetMeetingId(),
                resolution.targetZone(),
                resolution.targetPoolType(),
                resolution.status(),
                resolution.reason(),
                resolution.retryable(),
                resolution.resolvedAt(),
                createdAt,
                updatedAt,
                version
        );
    }

    public boolean isTerminalResolved() {
        return resolutionStatus == CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING
                || resolutionStatus == CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE;
    }

    public boolean isPendingExternalAnnouncement() {
        return resolutionStatus == CarryForwardResolutionStatus.PENDING_EXTERNAL_ANNOUNCEMENT;
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }

    private static String normalize(String value) {
        return requireText(value, "value").toUpperCase(Locale.ROOT);
    }
}
