package com.zero.settlement.domain.core.resulting;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Selection-level dividend output row for result reporting.
 */
public record DividendDeclarationLine(String selectionKey,
                                      BigDecimal theoreticalAllocationWeight,
                                      BigDecimal finalPayoutAllocationWeight,
                                      BigDecimal winningUnits,
                                      BigDecimal rawDividend,
                                      BigDecimal declaredDividend,
                                      BigDecimal dividendPayable,
                                      BigDecimal fraction,
                                      BigDecimal subsidyTopUp,
                                      String status) {

    public DividendDeclarationLine {
        Objects.requireNonNull(selectionKey, "selectionKey");
        theoreticalAllocationWeight = zeroIfNull(theoreticalAllocationWeight);
        finalPayoutAllocationWeight = zeroIfNull(finalPayoutAllocationWeight);
        winningUnits = zeroIfNull(winningUnits);
        rawDividend = zeroIfNull(rawDividend);
        declaredDividend = zeroIfNull(declaredDividend);
        dividendPayable = zeroIfNull(dividendPayable);
        fraction = zeroIfNull(fraction);
        subsidyTopUp = zeroIfNull(subsidyTopUp);
        status = status == null ? "UNBACKED" : status;
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
