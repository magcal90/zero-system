package com.zero.settlement.domain.application.service.carryforward;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record CarryForwardRaceScheduleProjection(String raceId,
                                                 String meetingId,
                                                 String meetingCode,
                                                 String zone,
                                                 int raceNumber,
                                                 Instant scheduledStartTime,
                                                 CarryForwardRaceStatus raceStatus,
                                                 Set<String> offeredPoolTypes,
                                                 Set<String> unavailablePoolTypes,
                                                 Instant raceFactsUpdatedAt,
                                                 Instant poolFactsUpdatedAt,
                                                 Instant updatedAt) {

    public CarryForwardRaceScheduleProjection {
        raceId = requireText(raceId, "raceId");
        meetingId = requireText(meetingId, "meetingId");
        meetingCode = requireText(meetingCode, "meetingCode");
        zone = requireText(zone, "zone").toUpperCase(Locale.ROOT);
        if (raceNumber < 0) {
            throw new IllegalArgumentException("raceNumber must be >= 0");
        }
        Objects.requireNonNull(scheduledStartTime, "scheduledStartTime");
        Objects.requireNonNull(raceStatus, "raceStatus");
        Objects.requireNonNull(raceFactsUpdatedAt, "raceFactsUpdatedAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        offeredPoolTypes = canonicalSet(offeredPoolTypes);
        unavailablePoolTypes = canonicalSet(unavailablePoolTypes);
    }

    public CarryForwardRaceScheduleProjection(String raceId,
                                              String meetingId,
                                              String meetingCode,
                                              String zone,
                                              int raceNumber,
                                              Instant scheduledStartTime,
                                              CarryForwardRaceStatus raceStatus,
                                              Set<String> offeredPoolTypes,
                                              Set<String> unavailablePoolTypes,
                                              Instant updatedAt) {
        this(
                raceId,
                meetingId,
                meetingCode,
                zone,
                raceNumber,
                scheduledStartTime,
                raceStatus,
                offeredPoolTypes,
                unavailablePoolTypes,
                updatedAt,
                null,
                updatedAt
        );
    }

    public CarryForwardRaceScheduleProjection withRaceFacts(String meetingId,
                                                            String meetingCode,
                                                            String zone,
                                                            int raceNumber,
                                                            Instant scheduledStartTime,
                                                            CarryForwardRaceStatus raceStatus,
                                                            Instant updatedAt) {
        return new CarryForwardRaceScheduleProjection(
                raceId,
                meetingId,
                meetingCode,
                zone,
                raceNumber,
                scheduledStartTime,
                raceStatus,
                offeredPoolTypes,
                unavailablePoolTypes,
                updatedAt,
                poolFactsUpdatedAt,
                max(updatedAt, poolFactsUpdatedAt)
        );
    }

    public CarryForwardRaceScheduleProjection withRaceStatus(CarryForwardRaceStatus raceStatus,
                                                            Instant updatedAt) {
        return new CarryForwardRaceScheduleProjection(
                raceId,
                meetingId,
                meetingCode,
                zone,
                raceNumber,
                scheduledStartTime,
                raceStatus,
                offeredPoolTypes,
                unavailablePoolTypes,
                updatedAt,
                poolFactsUpdatedAt,
                max(updatedAt, poolFactsUpdatedAt)
        );
    }

    public CarryForwardRaceScheduleProjection withPoolOffered(String poolType, Instant updatedAt) {
        Set<String> offered = new java.util.LinkedHashSet<>(offeredPoolTypes);
        offered.add(requireText(poolType, "poolType").toUpperCase(Locale.ROOT));
        Set<String> unavailable = new java.util.LinkedHashSet<>(unavailablePoolTypes);
        unavailable.remove(poolType.toUpperCase(Locale.ROOT));
        return new CarryForwardRaceScheduleProjection(
                raceId,
                meetingId,
                meetingCode,
                zone,
                raceNumber,
                scheduledStartTime,
                raceStatus,
                offered,
                unavailable,
                raceFactsUpdatedAt,
                updatedAt,
                max(raceFactsUpdatedAt, updatedAt)
        );
    }

    public CarryForwardRaceScheduleProjection withPoolUnavailable(String poolType, Instant updatedAt) {
        String canonicalPoolType = requireText(poolType, "poolType").toUpperCase(Locale.ROOT);
        Set<String> unavailable = new java.util.LinkedHashSet<>(unavailablePoolTypes);
        unavailable.add(canonicalPoolType);
        return new CarryForwardRaceScheduleProjection(
                raceId,
                meetingId,
                meetingCode,
                zone,
                raceNumber,
                scheduledStartTime,
                raceStatus,
                offeredPoolTypes,
                unavailable,
                raceFactsUpdatedAt,
                updatedAt,
                max(raceFactsUpdatedAt, updatedAt)
        );
    }

    private static Instant max(Instant left, Instant right) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        return left.isAfter(right) ? left : right;
    }

    private static Set<String> canonicalSet(Set<String> values) {
        if (values == null || values.isEmpty()) {
            return Set.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(value -> value.toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }
}
