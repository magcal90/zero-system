package com.zero.settlement.domain.core;

import com.zero.common.domain.events.bets.BetSettlementStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Performs settlement calculations using declared dividends.
 */
public final class SettlementCalculator {

    public SettlementComputation settle(List<SettlementBet> bets,
                                        Map<Integer, BigDecimal> dividends,
                                        Instant settledAt) {
        Objects.requireNonNull(bets, "bets");
        Objects.requireNonNull(dividends, "dividends");
        Objects.requireNonNull(settledAt, "settledAt");

        List<BetSettlementOutcome> outcomes = new ArrayList<>(bets.size());
        BigDecimal totalPayout = BigDecimal.ZERO;

        for (SettlementBet bet : bets) {
            BigDecimal dividend = dividends.get(bet.selectionIndex());
            BetSettlementStatus status;
            BigDecimal payout;
            BigDecimal refund;

            if (bet.selectionIndex() < 0) {
                payout = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
                refund = bet.stake().setScale(2, RoundingMode.HALF_UP);
                status = BetSettlementStatus.REFUNDED;
            } else if (dividend != null && dividend.signum() > 0) {
                payout = dividend.multiply(bet.stake()).setScale(2, RoundingMode.HALF_UP);
                refund = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
                status = BetSettlementStatus.WON;
            } else if (dividend != null && dividend.signum() == 0) {
                payout = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
                refund = bet.stake().setScale(2, RoundingMode.HALF_UP);
                status = BetSettlementStatus.REFUNDED;
            } else {
                payout = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
                refund = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
                status = BetSettlementStatus.LOST;
            }

            totalPayout = totalPayout.add(payout);
            outcomes.add(new BetSettlementOutcome(
                    bet.betId(),
                    status,
                    payout,
                    refund,
                    settledAt
            ));
        }

        return new SettlementComputation(outcomes, totalPayout.setScale(2, RoundingMode.UNNECESSARY));
    }
}
