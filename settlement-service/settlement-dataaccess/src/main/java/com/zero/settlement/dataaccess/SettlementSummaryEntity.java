package com.zero.settlement.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "settlement_summary")
public class SettlementSummaryEntity {

    @Id
    private String settlementId;

    @Column(nullable = false)
    private String poolId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalPayout;

    private Long totalBets;

    @Column(nullable = false)
    private Instant completedAt;

    @Column(length = 3)
    private String currency;

    protected SettlementSummaryEntity() {
    }

    SettlementSummaryEntity(String settlementId,
                             String poolId,
                             BigDecimal totalPayout,
                             Long totalBets,
                             Instant completedAt,
                             String currency) {
        this.settlementId = settlementId;
        this.poolId = poolId;
        this.totalPayout = totalPayout;
        this.totalBets = totalBets;
        this.completedAt = completedAt;
        this.currency = currency;
    }

    public String getSettlementId() {
        return settlementId;
    }

    public String getPoolId() {
        return poolId;
    }

    public BigDecimal getTotalPayout() {
        return totalPayout;
    }

    public Long getTotalBets() {
        return totalBets;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public String getCurrency() {
        return currency;
    }
}
