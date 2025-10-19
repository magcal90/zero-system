package com.zero.settlement.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bet_settlement")
public class BetSettlementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String settlementId;

    @Column(nullable = false)
    private String betId;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal payout;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal refund;

    @Column(nullable = false)
    private Instant settledAt;

    @Column(length = 3)
    private String currency;

    protected BetSettlementEntity() {
    }

    BetSettlementEntity(String settlementId,
                        String betId,
                        String status,
                        BigDecimal payout,
                        BigDecimal refund,
                        Instant settledAt,
                        String currency) {
        this.settlementId = settlementId;
        this.betId = betId;
        this.status = status;
        this.payout = payout;
        this.refund = refund;
        this.settledAt = settledAt;
        this.currency = currency;
    }

    Long getId() {
        return id;
    }

    public String getSettlementId() {
        return settlementId;
    }

    public String getBetId() {
        return betId;
    }

    public String getStatus() {
        return status;
    }

    public BigDecimal getPayout() {
        return payout;
    }

    public BigDecimal getRefund() {
        return refund;
    }

    public Instant getSettledAt() {
        return settledAt;
    }

    public String getCurrency() {
        return currency;
    }
}
