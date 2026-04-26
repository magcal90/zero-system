package com.zero.eventinfo.domain.model;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Read-side aggregate representing the customer-facing state of a race.
 */
public final class RaceView {

    private final UUID raceId;
    private final UUID meetingId;
    private final int raceNumber;
    private OffsetDateTime scheduledStartTime;
    private String meetingName;
    private String venue;
    private RacePhase phase;
    private Instant openedAt;
    private Instant closedAt;
    private Instant cancelledAt;
    private String cancellationReason;
    private String officialOutcome;
    private Instant resultPublishedAt;
    private long totalStakeCents;
    private long totalPayoutCents;
    private long totalWalletCreditsCents;
    private Instant updatedAt;

    private final Map<UUID, PoolView> pools = new LinkedHashMap<>();

    private RaceView(UUID raceId,
                     UUID meetingId,
                     int raceNumber,
                     OffsetDateTime scheduledStartTime,
                     String meetingName,
                     String venue,
                     RacePhase phase,
                     Instant updatedAt) {
        this.raceId = Objects.requireNonNull(raceId, "raceId must not be null");
        this.meetingId = Objects.requireNonNull(meetingId, "meetingId must not be null");
        if (raceNumber <= 0) {
            throw new IllegalArgumentException("raceNumber must be positive");
        }
        this.raceNumber = raceNumber;
        this.scheduledStartTime = Objects.requireNonNull(scheduledStartTime, "scheduledStartTime must not be null");
        this.meetingName = normalise(meetingName);
        this.venue = normalise(venue);
        this.phase = Objects.requireNonNull(phase, "phase must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public static RaceView schedule(UUID raceId,
                                    UUID meetingId,
                                    int raceNumber,
                                    OffsetDateTime scheduledStartTime,
                                    String meetingName,
                                    String venue,
                                    Instant createdAt) {
        return new RaceView(raceId, meetingId, raceNumber, scheduledStartTime, meetingName, venue,
                RacePhase.SCHEDULED, createdAt);
    }

    public UUID raceId() {
        return raceId;
    }

    public UUID meetingId() {
        return meetingId;
    }

    public int raceNumber() {
        return raceNumber;
    }

    public OffsetDateTime scheduledStartTime() {
        return scheduledStartTime;
    }

    public Optional<String> meetingName() {
        return Optional.ofNullable(meetingName);
    }

    public Optional<String> venue() {
        return Optional.ofNullable(venue);
    }

    public RacePhase phase() {
        return phase;
    }

    public Optional<Instant> openedAt() {
        return Optional.ofNullable(openedAt);
    }

    public Optional<Instant> closedAt() {
        return Optional.ofNullable(closedAt);
    }

    public Optional<Instant> cancelledAt() {
        return Optional.ofNullable(cancelledAt);
    }

    public Optional<String> cancellationReason() {
        return Optional.ofNullable(cancellationReason);
    }

    public Optional<String> officialOutcome() {
        return Optional.ofNullable(officialOutcome);
    }

    public Optional<Instant> resultPublishedAt() {
        return Optional.ofNullable(resultPublishedAt);
    }

    public long totalStakeCents() {
        return totalStakeCents;
    }

    public long totalPayoutCents() {
        return totalPayoutCents;
    }

    public long totalWalletCreditsCents() {
        return totalWalletCreditsCents;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public List<PoolView> pools() {
        return Collections.unmodifiableList(new ArrayList<>(pools.values()));
    }

    public PoolView pool(UUID poolId) {
        return pools.get(poolId);
    }

    public void applyRaceOpened(Instant occurredAt) {
        ensureForwardTransition(RacePhase.SCHEDULED, RacePhase.OPEN);
        this.phase = RacePhase.OPEN;
        this.openedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        this.updatedAt = occurredAt;
    }

    public void applyRaceClosed(Instant occurredAt) {
        ensureForwardTransition(RacePhase.OPEN, RacePhase.CLOSED);
        this.phase = RacePhase.CLOSED;
        this.closedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        this.updatedAt = occurredAt;
    }

    public void applyRaceResult(String officialOutcome, Instant publishedAt) {
        ensureForwardTransition(RacePhase.CLOSED, RacePhase.RESULTED);
        if (resultPublishedAt != null && publishedAt.isBefore(resultPublishedAt)) {
            return;
        }
        this.phase = RacePhase.RESULTED;
        this.officialOutcome = Objects.requireNonNull(officialOutcome, "officialOutcome must not be null").trim();
        this.resultPublishedAt = Objects.requireNonNull(publishedAt, "publishedAt must not be null");
        this.updatedAt = publishedAt;
    }

    public void applyRaceCancelled(String reason, Instant occurredAt) {
        if (phase == RacePhase.RESULTED) {
            return;
        }
        this.phase = RacePhase.CANCELLED;
        this.cancellationReason = normalise(reason);
        this.cancelledAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        this.updatedAt = occurredAt;
    }

    public void updateSchedule(OffsetDateTime newSchedule) {
        this.scheduledStartTime = Objects.requireNonNull(newSchedule, "newSchedule must not be null");
    }

    public void updateMetadata(String meetingName, String venue) {
        this.meetingName = normalise(meetingName);
        this.venue = normalise(venue);
    }

    public void upsertPool(UUID poolId, String poolCode) {
        pools.computeIfAbsent(poolId, id -> PoolView.create(id, poolCode));
    }

    public void updatePoolTotals(UUID poolId, String poolCode, long stakeCents, Instant updatedAt) {
        PoolView poolView = pools.computeIfAbsent(poolId, id -> PoolView.create(id, poolCode));
        poolView.updateTotals(stakeCents, updatedAt);
        recalculateTotalStake();
        this.updatedAt = updatedAt;
    }

    public void updatePoolSelectionTotal(UUID poolId,
                                         String poolCode,
                                         long poolStakeCents,
                                         String selectionKey,
                                         long selectionTotalCents,
                                         Instant updatedAt) {
        updatePoolSelectionTotal(poolId, poolCode, poolStakeCents, selectionKey, null, selectionTotalCents, updatedAt);
    }

    public void updatePoolSelectionTotal(UUID poolId,
                                         String poolCode,
                                         long poolStakeCents,
                                         String selectionKey,
                                         SelectionRef selectionRef,
                                         long selectionTotalCents,
                                         Instant updatedAt) {
        PoolView poolView = pools.computeIfAbsent(poolId, id -> PoolView.create(id, poolCode));
        poolView.updateTotals(poolStakeCents, updatedAt);
        poolView.updateSelectionTotal(selectionKey, selectionRef, selectionTotalCents, updatedAt);
        recalculateTotalStake();
        this.updatedAt = updatedAt;
    }

    public void declareDividend(UUID poolId, long dividendCents) {
        PoolView poolView = pools.get(poolId);
        if (poolView != null) {
            poolView.declareDividend(dividendCents, updatedAt);
        }
    }

    public void declareDividend(UUID poolId, long dividendCents, Instant declaredAt) {
        PoolView poolView = pools.get(poolId);
        if (poolView != null) {
            poolView.declareDividend(dividendCents, declaredAt);
            this.updatedAt = declaredAt;
        }
    }

    public void applyPoolSettlement(UUID poolId, long settledPayoutCents, Instant settledAt) {
        PoolView poolView = pools.get(poolId);
        if (poolView == null) {
            return;
        }
        poolView.applySettledPayout(settledPayoutCents, settledAt);
        recalculateTotalPayout();
        this.updatedAt = settledAt;
    }

    public void recordBetSettlement(long payoutCents, Instant occurredAt) {
        if (payoutCents < 0) {
            throw new IllegalArgumentException("payoutCents must be non-negative");
        }
        this.totalPayoutCents += payoutCents;
        this.updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public void recordWalletCredit(long creditCents, Instant occurredAt) {
        if (creditCents < 0) {
            throw new IllegalArgumentException("creditCents must be non-negative");
        }
        this.totalWalletCreditsCents += creditCents;
        this.updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static RaceView restore(UUID raceId,
                                   UUID meetingId,
                                   int raceNumber,
                                   OffsetDateTime scheduledStartTime,
                                   String meetingName,
                                   String venue,
                                   RacePhase phase,
                                   Instant openedAt,
                                   Instant closedAt,
                                   Instant cancelledAt,
                                   String cancellationReason,
                                   String officialOutcome,
                                   Instant resultPublishedAt,
                                   long totalStakeCents,
                                   long totalPayoutCents,
                                   long totalWalletCreditsCents,
                                   Instant updatedAt,
                                   List<PoolView> poolViews) {
        RaceView view = new RaceView(raceId, meetingId, raceNumber, scheduledStartTime,
                meetingName, venue, phase, updatedAt);
        view.openedAt = openedAt;
        view.closedAt = closedAt;
        view.cancelledAt = cancelledAt;
        view.cancellationReason = normalise(cancellationReason);
        view.officialOutcome = normalise(officialOutcome);
        view.resultPublishedAt = resultPublishedAt;
        view.totalStakeCents = totalStakeCents;
        view.totalPayoutCents = totalPayoutCents;
        view.totalWalletCreditsCents = totalWalletCreditsCents;
        if (poolViews != null) {
            poolViews.forEach(pool -> view.pools.put(pool.poolId(), pool));
        }
        return view;
    }

    private void ensureForwardTransition(RacePhase expected, RacePhase target) {
        if (phase != expected && phase != target) {
            throw new IllegalStateException(
                    "Race %s cannot transition from %s to %s".formatted(raceId, phase, target));
        }
    }

    private void recalculateTotalStake() {
        this.totalStakeCents = pools.values().stream()
                .mapToLong(PoolView::totalStakeCents)
                .sum();
    }

    private void recalculateTotalPayout() {
        this.totalPayoutCents = pools.values().stream()
                .mapToLong(PoolView::settledPayoutCents)
                .sum();
    }

    private static String normalise(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
