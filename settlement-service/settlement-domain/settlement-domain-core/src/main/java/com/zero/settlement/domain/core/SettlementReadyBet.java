package com.zero.settlement.domain.core;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.shared.Money;

import java.time.Instant;
import java.util.List;


public final class SettlementReadyBet {

    private final String betId;
    private final String ticketId;
    private final String accountId;
    private final String raceId;
    private final String poolId;
    private final BetPoolType poolType;

    private final Money stake;
    private final String currency;

    private final long winMask;
    private final List<Long> masks;

    private final Instant acceptedAt;

    public SettlementReadyBet(
            String betId,
            String ticketId,
            String accountId,
            String raceId,
            String poolId,
            BetPoolType poolType,
            Money stake,
            String currency,
            long winMask,
            List<Long> masks,
            Instant acceptedAt
    ) {
        this.betId = betId;
        this.ticketId = ticketId;
        this.accountId = accountId;
        this.raceId = raceId;
        this.poolId = poolId;
        this.poolType = poolType;
        this.stake = stake;
        this.currency = currency;
        this.winMask = winMask;
        this.masks = List.copyOf(masks); // defensive copy if you want immutability
        this.acceptedAt = acceptedAt;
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

    public String getRaceId() {
        return raceId;
    }

    public String getPoolId() {
        return poolId;
    }

    public BetPoolType getPoolType() {
        return poolType;
    }

    public Money getStake() {
        return stake;
    }

    public String getCurrency() {
        return currency;
    }

    public long getWinMask() {
        return winMask;
    }

    public List<Long> getMasks() {
        return masks;
    }

    public Instant getAcceptedAt() {
        return acceptedAt;
    }
}
