package com.zero.settlement.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "settlement_carry_forward_pending_pool_event")
@IdClass(PendingCarryForwardPoolEventId.class)
class PendingCarryForwardPoolEventEntity {

    @Id
    @Column(name = "race_id", nullable = false)
    private String raceId;

    @Id
    @Column(name = "pool_type", nullable = false, length = 64)
    private String poolType;

    @Column(name = "pool_availability", nullable = false, length = 64)
    private String poolAvailability;

    @Column(name = "source_occurred_at", nullable = false)
    private Instant sourceOccurredAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PendingCarryForwardPoolEventEntity() {
    }

    PendingCarryForwardPoolEventEntity(String raceId,
                                       String poolType,
                                       String poolAvailability,
                                       Instant sourceOccurredAt,
                                       Instant createdAt,
                                       Instant updatedAt) {
        this.raceId = raceId;
        this.poolType = poolType;
        this.poolAvailability = poolAvailability;
        this.sourceOccurredAt = sourceOccurredAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    String getRaceId() {
        return raceId;
    }

    String getPoolType() {
        return poolType;
    }

    String getPoolAvailability() {
        return poolAvailability;
    }

    Instant getSourceOccurredAt() {
        return sourceOccurredAt;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
