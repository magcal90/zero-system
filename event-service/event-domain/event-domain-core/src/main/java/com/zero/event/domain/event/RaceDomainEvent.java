package com.zero.event.domain.event;

import com.zero.event.domain.model.LifecycleMetadata;

import java.time.Instant;
import java.util.UUID;

/**
 * Marker interface for all domain events emitted by the Event Service.
 */
public interface RaceDomainEvent {
    UUID eventId();

    UUID raceId();

    Instant occurredAt();

    LifecycleMetadata metadata();
}
