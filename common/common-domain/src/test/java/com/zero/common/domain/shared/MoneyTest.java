package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class MoneyTest {

    @Test
    void ofMajorEnforcesScale() {
        Money money = Money.ofMajor(new BigDecimal("12.34"), CurrencyCode.SGD);
        assertThat(money.amountMinor()).isEqualTo(1234);
        assertThat(money.asBigDecimal()).isEqualTo(new BigDecimal("12.34"));
    }

    @Test
    void addRequiresMatchingCurrency() {
        Money left = Money.ofMinor(1000, CurrencyCode.SGD);
        Money right = Money.ofMinor(500, CurrencyCode.SGD);

        assertThat(left.add(right).amountMinor()).isEqualTo(1500);

        Money otherCurrency = Money.ofMinor(100, CurrencyCode.USD);
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> left.add(otherCurrency));
    }

    @Test
    void multiplyAndApplyPercent() {
        Money stake = Money.ofMajor(new BigDecimal("5.00"), CurrencyCode.SGD);
        Money doubled = stake.multiply(2);
        assertThat(doubled.amountMinor()).isEqualTo(1000);

        Percent commission = Percent.ofFraction(new BigDecimal("0.18"));
        Money result = stake.apply(commission, RoundingMode.HALF_UP);
        assertThat(result.asBigDecimal()).isEqualTo(new BigDecimal("0.90"));
    }

    @Test
    void divideRoundsAccordingToCurrency() {
        Money amount = Money.ofMajor(new BigDecimal("10.00"), CurrencyCode.SGD);
        Money divided = amount.divide(3, RoundingMode.DOWN);
        assertThat(divided.asBigDecimal()).isEqualTo(new BigDecimal("3.33"));
    }
}
