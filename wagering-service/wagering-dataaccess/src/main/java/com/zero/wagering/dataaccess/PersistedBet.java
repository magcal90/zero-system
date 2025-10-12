package com.zero.wagering.dataaccess;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record PersistedBet(
        String betId,
        String accountId,
        String poolId,
        BigDecimal stakeFraction,
        BigDecimal baseStake,
        int combinationsCount,
        BigDecimal totalStake,
        String status,
        Instant createdAt,
        BetPoolType poolType,
        SelectionFormat selectionFormat,
        List<Long> placeMasks,
        Integer lineCount,
        Map<String, String> metadata) {

    @JsonCreator
    public PersistedBet(
            @JsonProperty("betId") String betId,
            @JsonProperty("accountId") String accountId,
            @JsonProperty("poolId") String poolId,
            @JsonProperty("stakeFraction") BigDecimal stakeFraction,
            @JsonProperty("baseStake") BigDecimal baseStake,
            @JsonProperty("combinationsCount") int combinationsCount,
            @JsonProperty("totalStake") BigDecimal totalStake,
            @JsonProperty("status") String status,
            @JsonProperty("createdAt") Instant createdAt,
            @JsonProperty("poolType") BetPoolType poolType,
            @JsonProperty("selectionFormat") SelectionFormat selectionFormat,
            @JsonProperty("placeMasks") List<Long> placeMasks,
            @JsonProperty("lineCount") Integer lineCount,
            @JsonProperty("metadata") Map<String, String> metadata) {
        this.betId = betId;
        this.accountId = accountId;
        this.poolId = poolId;
        this.stakeFraction = stakeFraction;
        this.baseStake = baseStake;
        this.combinationsCount = combinationsCount;
        this.totalStake = totalStake;
        this.status = status;
        this.createdAt = createdAt;
        this.poolType = poolType;
        this.selectionFormat = selectionFormat;
        this.placeMasks = placeMasks;
        this.lineCount = lineCount;
        this.metadata = metadata;
    }
}
