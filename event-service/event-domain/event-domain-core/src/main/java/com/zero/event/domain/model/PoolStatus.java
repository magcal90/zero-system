package com.zero.event.domain.model;

/**
 * Pool lifecycle as described in the Event Service pool lifecycle use case.
 */
public enum PoolStatus {
    DRAFT,
    ACTIVE,
    LOCKED,
    VOID
}
