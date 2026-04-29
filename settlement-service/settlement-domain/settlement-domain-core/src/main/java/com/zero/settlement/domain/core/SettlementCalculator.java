package com.zero.settlement.domain.core;

import com.zero.common.domain.bets.CanonicalSelectionRef;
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

    private final BigDecimal minimumDividendAmount;

    public SettlementCalculator() {
        this(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY));
    }

    public SettlementCalculator(BigDecimal minimumDividendAmount) {
        BigDecimal normalized = minimumDividendAmount == null
                ? BigDecimal.ZERO
                : minimumDividendAmount;
        if (normalized.signum() < 0) {
            throw new IllegalArgumentException("minimumDividendAmount must be >= 0");
        }
        this.minimumDividendAmount = normalized.setScale(2, RoundingMode.HALF_UP);
    }

    public SettlementComputation settle(List<SettlementBet> bets,
                                        Map<Integer, BigDecimal> dividends,
                                        Instant settledAt) {
        return settle(bets, dividends, Map.of(), settledAt);
    }

    public SettlementComputation settle(List<SettlementBet> bets,
                                        Map<Integer, BigDecimal> dividends,
                                        Map<CanonicalSelectionRef, BigDecimal> selectionRefDividends,
                                        Instant settledAt) {
        Objects.requireNonNull(bets, "bets");
        Objects.requireNonNull(dividends, "dividends");
        Objects.requireNonNull(selectionRefDividends, "selectionRefDividends");
        Objects.requireNonNull(settledAt, "settledAt");

        List<BetSettlementOutcome> outcomes = new ArrayList<>(bets.size());
        BigDecimal totalPayout = BigDecimal.ZERO;

        for (SettlementBet bet : bets) {
            BigDecimal dividend = resolveDividend(bet, dividends, selectionRefDividends);
            BetSettlementStatus status;
            BigDecimal payout;
            BigDecimal refund;

            if (bet.selectionIndex() < 0 && bet.selectionRef() == null) {
                payout = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
                refund = bet.stake().setScale(2, RoundingMode.HALF_UP);
                status = BetSettlementStatus.REFUNDED;
            } else if (dividend != null && dividend.signum() > 0) {
                BigDecimal declaredDividend = normalizeDividend(dividend);
                payout = declaredDividend.multiply(bet.stake()).setScale(2, RoundingMode.HALF_UP);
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

    private BigDecimal resolveDividend(SettlementBet bet,
                                       Map<Integer, BigDecimal> dividends,
                                       Map<CanonicalSelectionRef, BigDecimal> selectionRefDividends) {
        if (bet.selectionRef() != null) {
            return selectionRefDividends.get(bet.selectionRef());
        }
        if (bet.selectionIndex() >= 0 && isLegacyIndexOnlyBet(bet)) {
            return dividends.get(bet.selectionIndex());
        }
        return null;
    }

    private boolean isLegacyIndexOnlyBet(SettlementBet bet) {
        return bet.selectionKey() == null || bet.selectionKey().isBlank();
    }

    private BigDecimal normalizeDividend(BigDecimal dividend) {
        if (dividend == null || dividend.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        }
        BigDecimal normalized = dividend.setScale(2, RoundingMode.HALF_UP);
        if (minimumDividendAmount.signum() > 0 && normalized.compareTo(minimumDividendAmount) < 0) {
            return minimumDividendAmount;
        }
        return normalized;
    }
}
