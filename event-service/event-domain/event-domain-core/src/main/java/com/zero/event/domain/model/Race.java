package com.zero.event.domain.model;

import com.zero.event.domain.event.PoolActivatedEvent;
import com.zero.event.domain.event.PoolCancelledEvent;
import com.zero.event.domain.event.RaceCancelledEvent;
import com.zero.event.domain.event.RaceClosedEvent;
import com.zero.event.domain.event.RaceCreatedEvent;
import com.zero.event.domain.event.RaceDomainEvent;
import com.zero.event.domain.event.RaceOpenedEvent;
import com.zero.event.domain.event.RaceResultPublishedEvent;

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
 * Aggregate root for the Event bounded context. Manages the lifecycle of a race
 * and orchestrates pool transitions.
 */
public final class Race {

    private final UUID raceId;
    private final UUID meetingId;
    private final int raceNumber;
    private final OffsetDateTime scheduledStartTime;
    private final String meetingName;
    private final String venue;
    private final Instant createdAt;
    private final Map<UUID, Pool> pools;
    private final List<RaceDomainEvent> domainEvents = new ArrayList<>();

    private RaceStatus status;
    private RaceResult result;
    private String cancellationReason;
    private Instant updatedAt;

    private Race(UUID raceId,
                 UUID meetingId,
                 int raceNumber,
                 OffsetDateTime scheduledStartTime,
                 String meetingName,
                 String venue,
                 RaceStatus status,
                 List<Pool> initialPools,
                 Instant createdAt,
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
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.pools = new LinkedHashMap<>();
        if (initialPools != null) {
            initialPools.forEach(this::addPoolInternal);
        }
    }

    public static Race schedule(UUID raceId,
                                UUID meetingId,
                                int raceNumber,
                                OffsetDateTime scheduledStartTime,
                                String meetingName,
                                String venue,
                                List<Pool> pools,
                                Instant createdAt,
                                LifecycleMetadata metadata) {
        Objects.requireNonNull(metadata, "metadata must not be null");
        Race race = new Race(
                raceId,
                meetingId,
                raceNumber,
                scheduledStartTime,
                meetingName,
                venue,
                RaceStatus.SCHEDULED,
                pools,
                createdAt,
                createdAt
        );
        race.registerEvent(new RaceCreatedEvent(
                UUID.randomUUID(),
                raceId,
                meetingId,
                raceNumber,
                scheduledStartTime,
                meetingName,
                venue,
                createdAt,
                metadata
        ));
        return race;
    }

    public static Race restore(UUID raceId,
                               UUID meetingId,
                               int raceNumber,
                               OffsetDateTime scheduledStartTime,
                               String meetingName,
                               String venue,
                               RaceStatus status,
                               List<Pool> pools,
                               Instant createdAt,
                               Instant updatedAt,
                               RaceResult result,
                               String cancellationReason) {
        Race race = new Race(
                raceId,
                meetingId,
                raceNumber,
                scheduledStartTime,
                meetingName,
                venue,
                status,
                pools,
                createdAt,
                updatedAt
        );
        race.result = result;
        race.cancellationReason = normalise(cancellationReason);
        return race;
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

    public RaceStatus status() {
        return status;
    }

    public Optional<RaceResult> result() {
        return Optional.ofNullable(result);
    }

    public Optional<String> cancellationReason() {
        return Optional.ofNullable(cancellationReason);
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public List<Pool> pools() {
        return Collections.unmodifiableList(new ArrayList<>(pools.values()));
    }

    public boolean hasPool(UUID poolId) {
        return pools.containsKey(poolId);
    }

    public void addPool(Pool pool) {
        addPoolInternal(pool);
    }

    public void open(Instant occurredAt, LifecycleMetadata metadata) {
        Objects.requireNonNull(metadata, "metadata must not be null");
        ensureStatus(RaceStatus.SCHEDULED, "open");
        status = RaceStatus.OPEN;
        updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");

        registerEvent(new RaceOpenedEvent(
                UUID.randomUUID(),
                raceId,
                meetingId,
                raceNumber,
                scheduledStartTime,
                venue,
                occurredAt,
                metadata
        ));

        pools.values().forEach(pool -> {
            if (pool.isDraft()) {
                pool.activate();
                registerEvent(new PoolActivatedEvent(
                        UUID.randomUUID(),
                        raceId,
                        pool.poolId(),
                        pool.poolCode(),
                        occurredAt,
                        metadata
                ));
            }
        });
    }

    public void close(Instant occurredAt, LifecycleMetadata metadata) {
        Objects.requireNonNull(metadata, "metadata must not be null");
        ensureStatus(RaceStatus.OPEN, "close");
        status = RaceStatus.CLOSED;
        updatedAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");

        registerEvent(new RaceClosedEvent(
                UUID.randomUUID(),
                raceId,
                meetingId,
                raceNumber,
                pools.values().stream().map(Pool::poolId).toList(),
                occurredAt,
                metadata
        ));

        pools.values().forEach(Pool::lock);
    }

    public void publishResult(RaceResult raceResult, LifecycleMetadata metadata) {
        Objects.requireNonNull(metadata, "metadata must not be null");
        Objects.requireNonNull(raceResult, "raceResult must not be null");
        ensureStatus(RaceStatus.CLOSED, "publish result");
        status = RaceStatus.RESULTED;
        result = raceResult;
        updatedAt = raceResult.publishedAt();

        registerEvent(new RaceResultPublishedEvent(
                UUID.randomUUID(),
                raceId,
                meetingId,
                raceNumber,
                raceResult.officialOutcome(),
                raceResult.sourceSystem(),
                raceResult.remarks(),
                raceResult.publishedAt(),
                metadata
        ));
    }

    public void cancel(String reason, Instant occurredAt, LifecycleMetadata metadata) {
        Objects.requireNonNull(metadata, "metadata must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        if (status == RaceStatus.CANCELLED) {
            return;
        }
        if (status == RaceStatus.RESULTED || status == RaceStatus.SETTLED || status == RaceStatus.ARCHIVED) {
            throw new RaceLifecycleException(
                    "Race %s cannot be cancelled once results are published or settled".formatted(raceId));
        }
        status = RaceStatus.CANCELLED;
        cancellationReason = normalise(reason);
        updatedAt = occurredAt;

        registerEvent(new RaceCancelledEvent(
                UUID.randomUUID(),
                raceId,
                meetingId,
                raceNumber,
                cancellationReason,
                occurredAt,
                metadata
        ));

        pools.values().forEach(pool -> {
            if (pool.status() != PoolStatus.VOID) {
                pool.voidPool();
                registerEvent(new PoolCancelledEvent(
                        UUID.randomUUID(),
                        raceId,
                        pool.poolId(),
                        pool.poolCode(),
                        cancellationReason,
                        occurredAt,
                        metadata
                ));
            }
        });
    }

    public List<RaceDomainEvent> pullDomainEvents() {
        if (domainEvents.isEmpty()) {
            return List.of();
        }
        List<RaceDomainEvent> snapshot = List.copyOf(domainEvents);
        domainEvents.clear();
        return snapshot;
    }

    private void ensureStatus(RaceStatus expected, String action) {
        if (status != expected) {
            throw new RaceLifecycleException(
                    "Race %s cannot %s from %s state".formatted(raceId, action, status));
        }
    }

    private void addPoolInternal(Pool pool) {
        Objects.requireNonNull(pool, "pool must not be null");
        if (pools.containsKey(pool.poolId())) {
            throw new IllegalArgumentException("Pool %s already exists for race %s".formatted(pool.poolId(), raceId));
        }
        pools.put(pool.poolId(), pool);
    }

    private void registerEvent(RaceDomainEvent event) {
        domainEvents.add(Objects.requireNonNull(event, "event must not be null"));
    }

    private static String normalise(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
