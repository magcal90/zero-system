package com.zero.dividend.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "dividend_pool_snapshot")
class PoolSnapshotEntity {

    @Id
    private String poolId;

    @Column(nullable = false)
    private String raceId;

    @Column(precision = 19, scale = 2)
    private BigDecimal grossTotal;

    @Column(precision = 19, scale = 2)
    private BigDecimal netTotal;

    @Convert(converter = IntegerBigDecimalMapConverter.class)
    @Column(columnDefinition = "TEXT")
    private Map<Integer, BigDecimal> selectionTotals;

    private String state;

    @Column
    private Instant snapshotAt;

    private Long totalBets;

    @Column(length = 3)
    private String currency;

    protected PoolSnapshotEntity() {
    }

    PoolSnapshotEntity(String poolId,
                       String raceId,
                       BigDecimal grossTotal,
                       BigDecimal netTotal,
                       Map<Integer, BigDecimal> selectionTotals,
                       String state,
                       Instant snapshotAt,
                       Long totalBets,
                       String currency) {
        this.poolId = poolId;
        this.raceId = raceId;
        this.grossTotal = grossTotal;
        this.netTotal = netTotal;
        this.selectionTotals = selectionTotals;
        this.state = state;
        this.snapshotAt = snapshotAt;
        this.totalBets = totalBets;
        this.currency = currency;
    }

    String getPoolId() {
        return poolId;
    }

    String getRaceId() {
        return raceId;
    }

    BigDecimal getGrossTotal() {
        return grossTotal;
    }

    BigDecimal getNetTotal() {
        return netTotal;
    }

    Map<Integer, BigDecimal> getSelectionTotals() {
        return selectionTotals;
    }

    String getState() {
        return state;
    }

    Instant getSnapshotAt() {
        return snapshotAt;
    }

    Long getTotalBets() {
        return totalBets;
    }

    String getCurrency() {
        return currency;
    }
}
