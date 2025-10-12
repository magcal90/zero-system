package com.zero.pool.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "pool_ledger")
class PoolLedgerEntity {

    @Id
    private String poolId;

    @Column(nullable = false)
    private String poolType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalStake;

    @Column(nullable = false)
    private Instant updatedAt;

    @Convert(converter = SelectionTotalsConverter.class)
    @Column(name = "selection_totals", columnDefinition = "TEXT")
    private Map<String, BigDecimal> selectionTotals;

    protected PoolLedgerEntity() {
    }

    PoolLedgerEntity(String poolId,
                     String poolType,
                     BigDecimal totalStake,
                     Map<String, BigDecimal> selectionTotals,
                     Instant updatedAt) {
        this.poolId = poolId;
        this.poolType = poolType;
        this.totalStake = totalStake;
        this.selectionTotals = selectionTotals;
        this.updatedAt = updatedAt;
    }

    String getPoolId() {
        return poolId;
    }

    String getPoolType() {
        return poolType;
    }

    BigDecimal getTotalStake() {
        return totalStake;
    }

    Map<String, BigDecimal> getSelectionTotals() {
        return selectionTotals;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
