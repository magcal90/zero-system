package com.zero.settlement.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "settlement_resulting_pool_snapshot")
class ResultingPoolSnapshotEntity {

    @Id
    private String poolId;

    @Column(nullable = false)
    private String raceId;

    @Column(nullable = false)
    private String poolType;

    @Column(precision = 19, scale = 2)
    private BigDecimal grossTotal;

    @Column(precision = 19, scale = 2)
    private BigDecimal netTotal;

    @Convert(converter = IntegerBigDecimalMapConverter.class)
    @Column(length = 4000)
    private Map<Integer, BigDecimal> selectionTotals;

    private String state;
    private Instant snapshotAt;
    private Long totalBets;

    @Column(length = 3)
    private String currency;

    @Column(precision = 19, scale = 8)
    private BigDecimal commissionRate;

    protected ResultingPoolSnapshotEntity() {
    }

    ResultingPoolSnapshotEntity(String poolId,
                                String raceId,
                                String poolType,
                                BigDecimal grossTotal,
                                BigDecimal netTotal,
                                Map<Integer, BigDecimal> selectionTotals,
                                String state,
                                Instant snapshotAt,
                                Long totalBets,
                                String currency,
                                BigDecimal commissionRate) {
        this.poolId = poolId;
        this.raceId = raceId;
        this.poolType = poolType;
        this.grossTotal = grossTotal;
        this.netTotal = netTotal;
        this.selectionTotals = selectionTotals;
        this.state = state;
        this.snapshotAt = snapshotAt;
        this.totalBets = totalBets;
        this.currency = currency;
        this.commissionRate = commissionRate;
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

    BigDecimal getCommissionRate() {
        return commissionRate;
    }
}
