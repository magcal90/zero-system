package com.zero.event.domain.model;

/**
 * Represents the lifecycle stages of a race managed by the Event Service.
 */
public enum RaceStatus {
    SCHEDULED,
    OPEN,
    CLOSED,
    RESULTED,
    SETTLED,
    ARCHIVED,
    CANCELLED
}
