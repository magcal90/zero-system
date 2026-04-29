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
    private String status;

    @Column(name = "selection_totals", columnDefinition = "TEXT")
    @Convert(converter = StringSelectionTotalsConverter.class)
    private Map<String, BigDecimal> selectionTotals;

    @Column(name = "selection_ref_totals", columnDefinition = "TEXT")
    @Convert(converter = StringSelectionTotalsConverter.class)
    private Map<String, BigDecimal> selectionRefTotals;

    @Column(name = "total_bets")
    private Long totalBets;

    @Column(name = "race_id")
    private String raceId;

    @Column(name = "currency", length = 3)
    private String currency;

    @Column(name = "commission_rate", precision = 5, scale = 4)
    private BigDecimal commissionRate;

    @Column(nullable = false)
    private Instant updatedAt;

    @Column(name = "locked_at")
    private Instant lockedAt;

    protected PoolLedgerEntity() {
    }

    PoolLedgerEntity(String poolId,
                     String poolType,
                     BigDecimal totalStake,
                     String status,
                     Map<String, BigDecimal> selectionTotals,
                     Map<String, BigDecimal> selectionRefTotals,
                     Long totalBets,
                     String raceId,
                     String currency,
                     BigDecimal commissionRate,
                     Instant updatedAt,
                     Instant lockedAt) {
        this.poolId = poolId;
        this.poolType = poolType;
        this.totalStake = totalStake;
        this.selectionTotals = selectionTotals;
        this.selectionRefTotals = selectionRefTotals;
        this.status = status;
        this.totalBets = totalBets;
        this.raceId = raceId;
        this.currency = currency;
        this.commissionRate = commissionRate;
        this.updatedAt = updatedAt;
        this.lockedAt = lockedAt;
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

    Map<String, BigDecimal> getSelectionRefTotals() {
        return selectionRefTotals;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    String getStatus() {
        return status;
    }

    Long getTotalBets() {
        return totalBets;
    }

    String getRaceId() {
        return raceId;
    }

    String getCurrency() {
        return currency;
    }

    BigDecimal getCommissionRate() {
        return commissionRate;
    }

    Instant getLockedAt() {
        return lockedAt;
    }
}
