package com.zero.settlement.domain.core.fixture.local;

import java.math.BigDecimal;
import java.util.List;

public record LocalDividendFixture(String name,
                                   String raceId,
                                   String product,
                                   String poolId,
                                   String poolType,
                                   int declaredStarterCount,
                                   String roundingPolicy,
                                   BigDecimal takeoutRate,
                                   BigDecimal incomingCarryForwardAmount,
                                   BigDecimal declaredAddedMoney,
                                   List<Bet> bets,
                                   List<Placing> raceResult,
                                   Expected expected) {

    public record Bet(String betId,
                      String selectionKey,
                      BigDecimal units,
                      boolean refunded) {
    }

    public record Placing(int position,
                          String runnerNumber) {
    }

    public record Expected(List<String> winningSelections,
                           BigDecimal grossPool,
                           BigDecimal refundAmount,
                           BigDecimal netInvestment,
                           BigDecimal takeout,
                           BigDecimal netPool,
                           List<SelectionExpected> theoreticalWinningSelections,
                           BigDecimal settlementTotal,
                           String poolOutcome,
                           BigDecimal carryForwardAmount,
                           BigDecimal voidRefundAmount) {
    }

    public record SelectionExpected(String selectionKey,
                                    String backedStatus,
                                    BigDecimal winningUnits,
                                    BigDecimal theoreticalAllocationWeight,
                                    BigDecimal finalPayoutAllocationWeight,
                                    BigDecimal allocatedNetPool,
                                    BigDecimal rawDividend,
                                    BigDecimal declaredDividend,
                                    BigDecimal dividendPayable,
                                    BigDecimal fraction,
                                    BigDecimal subsidyTopUp,
                                    String resultStatus) {
    }
}
