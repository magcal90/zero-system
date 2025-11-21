package com.zero.wagering.dataaccess;

import com.zero.wagering.domain.application.service.PoolAvailabilityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "wagering_pool_state")
class PoolAvailabilityEntity {

    @Id
    @Column(name = "pool_id", nullable = false, length = 64)
    private String poolId;

    @Column(name = "race_id", length = 64)
    private String raceId;

    @Column(name = "accepting", nullable = false)
    private boolean accepting;

    @Column(name = "close_at")
    private Instant closeAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PoolAvailabilityEntity() {
    }

    private PoolAvailabilityEntity(String poolId,
                                   String raceId,
                                   boolean accepting,
                                   Instant closeAt,
                                   Instant updatedAt) {
        this.poolId = poolId;
        this.raceId = raceId;
        this.accepting = accepting;
        this.closeAt = closeAt;
        this.updatedAt = updatedAt;
    }

    static PoolAvailabilityEntity fromStatus(PoolAvailabilityStatus status, Instant updatedAt) {
        return new PoolAvailabilityEntity(
                status.poolId(),
                status.raceId(),
                status.acceptingBets(),
                status.closeAt(),
                updatedAt
        );
    }

    PoolAvailabilityStatus toStatus() {
        return accepting
                ? PoolAvailabilityStatus.open(poolId, raceId, closeAt)
                : PoolAvailabilityStatus.closed(poolId, raceId, closeAt);
    }

    String getPoolId() {
        return poolId;
    }

    String getRaceId() {
        return raceId;
    }

    boolean isAccepting() {
        return accepting;
    }
}
