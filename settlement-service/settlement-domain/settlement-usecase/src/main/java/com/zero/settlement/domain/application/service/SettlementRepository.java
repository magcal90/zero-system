package com.zero.settlement.domain.application.service;

import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.SettlementBet;
import com.zero.settlement.domain.application.service.model.SettledBetBasis;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public interface SettlementRepository {

    void saveBet(SettlementBet bet);

    List<SettlementBet> findBetsByPoolId(String poolId);

    List<SettledBetBasis> findSettledBetsByPoolIdAndDividendVersion(String poolId, int dividendVersion);

    boolean hasSettledBetsForPoolAndDividendVersion(String poolId, int dividendVersion);

    void recordSettlement(String settlementId,
                          String poolId,
                          String raceId,
                          List<SettlementBet> bets,
                          List<BetSettlementOutcome> outcomes,
                          BigDecimal totalPayout,
                          String currency,
                          Instant settledAt,
                          int resultVersion,
                          int dividendVersion,
                          int previousDividendVersion);
}
