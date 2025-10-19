package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class StakeTest {

    @Test
    void computesTotalFromUnitFractionAndCombinations() {
        Money unit = Money.ofMajor(new BigDecimal("2.00"), CurrencyCode.SGD);
        BetUnit halfUnit = BetUnit.of(new BigDecimal("0.5"));
        Stake stake = Stake.of(unit, halfUnit, 4);

        assertEquals(new BigDecimal("4.00"), stake.totalStake().asBigDecimal());
        assertEquals(new BigDecimal("1.00"), stake.lineStake().asBigDecimal());
        assertEquals(4, stake.combinations());
    }

    @Test
    void rejectsInvalidInputs() {
        Money unit = Money.ofMajor(new BigDecimal("2.00"), CurrencyCode.SGD);

        assertThrows(IllegalArgumentException.class, () -> Stake.of(unit, BetUnit.ZERO, 2));
        assertThrows(IllegalArgumentException.class, () -> Stake.of(unit, BetUnit.ONE, 0));

        Money declaredTotal = Money.ofMajor(new BigDecimal("10.00"), CurrencyCode.SGD);
        assertThrows(IllegalArgumentException.class,
                () -> Stake.of(unit, BetUnit.ONE, 3, declaredTotal));
    }
}
