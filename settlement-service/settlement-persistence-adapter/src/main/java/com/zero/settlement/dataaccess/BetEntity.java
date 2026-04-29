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

    @Column(name = "selection_mask_1", nullable = false)
    private long selectionMask1;

    @Column(name = "selection_mask_2", nullable = false)
    private long selectionMask2;

    @Column(name = "selection_mask_3", nullable = false)
    private long selectionMask3;

    @Column(name = "selection_mask_4", nullable = false)
    private long selectionMask4;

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
              long selectionMask1,
              long selectionMask2,
              long selectionMask3,
              long selectionMask4,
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
        this.selectionMask1 = selectionMask1;
        this.selectionMask2 = selectionMask2;
        this.selectionMask3 = selectionMask3;
        this.selectionMask4 = selectionMask4;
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

    long getSelectionMask1() {
        return selectionMask1;
    }

    long getSelectionMask2() {
        return selectionMask2;
    }

    long getSelectionMask3() {
        return selectionMask3;
    }

    long getSelectionMask4() {
        return selectionMask4;
    }

    BigDecimal getStake() {
        return stake;
    }

    String getCurrency() {
        return currency;
    }
}
