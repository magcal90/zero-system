package com.zero.pool.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "pool_definition")
class PoolDefinitionEntity {

    @Id
    private String poolId;

    @Column(nullable = false)
    private String raceId;

    @Column(nullable = false)
    private String poolType;

    @Column(nullable = false)
    private String status;

    @Column(name = "commission_rate", precision = 5, scale = 4)
    private BigDecimal commissionRate;

    @Column(name = "minimum_stake", precision = 19, scale = 2)
    private BigDecimal minimumStake;

    @Column(length = 3, nullable = false)
    private String currency;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected PoolDefinitionEntity() {
    }

    PoolDefinitionEntity(String poolId,
                         String raceId,
                         String poolType,
                         String status,
                         BigDecimal commissionRate,
                         BigDecimal minimumStake,
                         String currency,
                         Instant createdAt,
                         Instant updatedAt) {
        this.poolId = poolId;
        this.raceId = raceId;
        this.poolType = poolType;
        this.status = status;
        this.commissionRate = commissionRate;
        this.minimumStake = minimumStake;
        this.currency = currency;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    String getPoolId() {
        return poolId;
    }

    String getRaceId() {
        return raceId;
    }

    String getPoolType() {
        return poolType;
    }

    String getStatus() {
        return status;
    }

    BigDecimal getCommissionRate() {
        return commissionRate;
    }

    BigDecimal getMinimumStake() {
        return minimumStake;
    }

    String getCurrency() {
        return currency;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
