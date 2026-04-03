package com.zero.pool.domain.application.service;

import java.time.Instant;
import java.util.Objects;

public record PoolReconciliationView(PoolOddsView oddsView, Instant expiresAt) {

    public PoolReconciliationView {
        Objects.requireNonNull(oddsView, "oddsView");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }
}
