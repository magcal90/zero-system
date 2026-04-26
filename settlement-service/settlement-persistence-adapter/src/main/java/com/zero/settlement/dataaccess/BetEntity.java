package com.zero.settlement.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "settlement_bet")
class BetEntity {

    @Id
    private String betId;

    private String ticketId;
    private String accountId;
    private String correlationId;
    private String payoutChannel;
    private String bettorFinality;
    private boolean rollBet;
    private Integer legNumber;
    private Integer totalLegs;

    @Column(nullable = false)
    private String poolId;

    @Column(nullable = false)
    private int selectionIndex;

    @Column(name = "selection_key")
    private String selectionKey;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal stake;

    @Column(length = 3)
    private String currency;

    protected BetEntity() {
    }

    BetEntity(String betId,
              String ticketId,
              String accountId,
              String correlationId,
              String payoutChannel,
              String bettorFinality,
              boolean rollBet,
              Integer legNumber,
              Integer totalLegs,
              String poolId,
              int selectionIndex,
              String selectionKey,
              BigDecimal stake,
              String currency) {
        this.betId = betId;
        this.ticketId = ticketId;
        this.accountId = accountId;
        this.correlationId = correlationId;
        this.payoutChannel = payoutChannel;
        this.bettorFinality = bettorFinality;
        this.rollBet = rollBet;
        this.legNumber = legNumber;
        this.totalLegs = totalLegs;
        this.poolId = poolId;
        this.selectionIndex = selectionIndex;
        this.selectionKey = selectionKey;
        this.stake = stake;
        this.currency = currency;
    }

    String getBetId() {
        return betId;
    }

    String getTicketId() {
        return ticketId;
    }

    String getAccountId() {
        return accountId;
    }

    String getCorrelationId() {
        return correlationId;
    }

    String getPayoutChannel() {
        return payoutChannel;
    }

    String getBettorFinality() {
        return bettorFinality;
    }

    boolean isRollBet() {
        return rollBet;
    }

    Integer getLegNumber() {
        return legNumber;
    }

    Integer getTotalLegs() {
        return totalLegs;
    }

    String getPoolId() {
        return poolId;
    }

    int getSelectionIndex() {
        return selectionIndex;
    }

    String getSelectionKey() {
        return selectionKey;
    }

    BigDecimal getStake() {
        return stake;
    }

    String getCurrency() {
        return currency;
    }
}
