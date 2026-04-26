package com.zero.settlement.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bet_settlement",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_bet_settlement_bet_pool_dividend_version",
                columnNames = {"bet_id", "pool_id", "dividend_version"}))
public class BetSettlementEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "settlement_id", nullable = false)
    private String settlementId;

    @Column(name = "bet_id", nullable = false)
    private String betId;

    @Column(name = "ticket_id")
    private String ticketId;

    @Column(name = "account_id")
    private String accountId;

    @Column(name = "correlation_id")
    private String correlationId;

    @Column(name = "payout_channel")
    private String payoutChannel;

    @Column(name = "bettor_finality")
    private String bettorFinality;

    @Column(name = "pool_id", nullable = false)
    private String poolId;

    @Column(name = "race_id", nullable = false)
    private String raceId;

    @Column(name = "selection_index", nullable = false)
    private int selectionIndex;

    @Column(name = "selection_key")
    private String selectionKey;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal stake;

    @Column(name = "result_version", nullable = false)
    private int resultVersion;

    @Column(name = "dividend_version", nullable = false)
    private int dividendVersion;

    @Column(name = "previous_dividend_version", nullable = false)
    private int previousDividendVersion;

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
                        String ticketId,
                        String accountId,
                        String correlationId,
                        String payoutChannel,
                        String bettorFinality,
                        String poolId,
                        String raceId,
                        int selectionIndex,
                        String selectionKey,
                        BigDecimal stake,
                        int resultVersion,
                        int dividendVersion,
                        int previousDividendVersion,
                        String status,
                        BigDecimal payout,
                        BigDecimal refund,
                        Instant settledAt,
                        String currency) {
        this.settlementId = settlementId;
        this.betId = betId;
        this.ticketId = ticketId;
        this.accountId = accountId;
        this.correlationId = correlationId;
        this.payoutChannel = payoutChannel;
        this.bettorFinality = bettorFinality;
        this.poolId = poolId;
        this.raceId = raceId;
        this.selectionIndex = selectionIndex;
        this.selectionKey = selectionKey;
        this.stake = stake;
        this.resultVersion = resultVersion;
        this.dividendVersion = dividendVersion;
        this.previousDividendVersion = previousDividendVersion;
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

    public String getTicketId() {
        return ticketId;
    }

    public String getAccountId() {
        return accountId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public String getPayoutChannel() {
        return payoutChannel;
    }

    public String getBettorFinality() {
        return bettorFinality;
    }

    public String getPoolId() {
        return poolId;
    }

    public String getRaceId() {
        return raceId;
    }

    public int getSelectionIndex() {
        return selectionIndex;
    }

    public String getSelectionKey() {
        return selectionKey;
    }

    public BigDecimal getStake() {
        return stake;
    }

    public int getResultVersion() {
        return resultVersion;
    }

    public int getDividendVersion() {
        return dividendVersion;
    }

    public int getPreviousDividendVersion() {
        return previousDividendVersion;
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
