package com.zero.settlement.domain.application.service.carryforward;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public record CarryForwardTargetResolution(String sourceDividendDeclarationId,
                                           Optional<String> targetRaceId,
                                           Optional<String> targetMeetingId,
                                           Optional<String> targetMeetingName,
                                           Optional<String> targetZone,
                                           String targetPoolType,
                                           CarryForwardResolutionStatus status,
                                           Optional<String> reason,
                                           Optional<Instant> resolvedAt,
                                           boolean retryable) {

    public CarryForwardTargetResolution {
        sourceDividendDeclarationId = requireText(sourceDividendDeclarationId, "sourceDividendDeclarationId");
        targetRaceId = targetRaceId == null ? Optional.empty() : targetRaceId;
        targetMeetingId = targetMeetingId == null ? Optional.empty() : targetMeetingId;
        targetMeetingName = targetMeetingName == null ? Optional.empty() : targetMeetingName;
        targetZone = targetZone == null ? Optional.empty() : targetZone.map(zone -> zone.toUpperCase(Locale.ROOT));
        targetPoolType = requireText(targetPoolType, "targetPoolType").toUpperCase(Locale.ROOT);
        Objects.requireNonNull(status, "status");
        reason = reason == null ? Optional.empty() : reason;
        resolvedAt = resolvedAt == null ? Optional.empty() : resolvedAt;
    }

    public String businessKey() {
        return sourceDividendDeclarationId + ":" + targetPoolType;
    }

    static CarryForwardTargetResolution resolved(CarryForwardTargetRequest request,
                                                 CarryForwardRaceCandidate target,
                                                 CarryForwardResolutionStatus status,
                                                 Instant resolvedAt) {
        return new CarryForwardTargetResolution(
                request.sourceDividendDeclarationId(),
                Optional.of(target.raceId()),
                Optional.of(target.meetingId()),
                Optional.of(target.meetingName()),
                Optional.of(target.zone()),
                request.poolType(),
                status,
                Optional.empty(),
                Optional.of(resolvedAt),
                false
        );
    }

    static CarryForwardTargetResolution unresolved(CarryForwardTargetRequest request,
                                                   CarryForwardResolutionStatus status,
                                                   String reason,
                                                   boolean retryable) {
        return new CarryForwardTargetResolution(
                request.sourceDividendDeclarationId(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                request.poolType(),
                status,
                Optional.of(reason),
                Optional.empty(),
                retryable
        );
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }
}
