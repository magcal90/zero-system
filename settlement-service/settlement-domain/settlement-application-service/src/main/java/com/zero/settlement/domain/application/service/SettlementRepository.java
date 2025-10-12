package com.zero.settlement.domain.application.service;

import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.SettlementBet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface SettlementRepository {

    void saveBet(SettlementBet bet);

    List<SettlementBet> findBetsByPoolId(String poolId);

    void recordSettlement(String settlementId,
                          String poolId,
                          List<SettlementBet> bets,
                          List<BetSettlementOutcome> outcomes,
                          BigDecimal totalPayout,
                          String currency,
                          Instant settledAt);
}
