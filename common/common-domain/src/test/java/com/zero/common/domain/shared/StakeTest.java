package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class StakeTest {

    @Test
    void computesTotalFromUnitFractionAndCombinations() {
        Money unit = Money.ofMajor(new BigDecimal("2.00"), CurrencyCode.SGD);
        BetUnit halfUnit = BetUnit.of(new BigDecimal("0.5"));
        Stake stake = Stake.of(unit, halfUnit, 4);

        assertThat(stake.totalStake().asBigDecimal()).isEqualTo(new BigDecimal("4.00"));
        assertThat(stake.lineStake().asBigDecimal()).isEqualTo(new BigDecimal("1.00"));
        assertThat(stake.combinations()).isEqualTo(4);
    }

    @Test
    void rejectsInvalidInputs() {
        Money unit = Money.ofMajor(new BigDecimal("2.00"), CurrencyCode.SGD);

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> Stake.of(unit, BetUnit.ZERO, 2));
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> Stake.of(unit, BetUnit.ONE, 0));

        Money declaredTotal = Money.ofMajor(new BigDecimal("10.00"), CurrencyCode.SGD);
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> Stake.of(unit, BetUnit.ONE, 3, declaredTotal));
    }
}
