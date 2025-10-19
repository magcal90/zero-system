package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class MoneyTest {

    @Test
    void ofMajorEnforcesScale() {
        Money money = Money.ofMajor(new BigDecimal("12.34"), CurrencyCode.SGD);
        assertEquals(1234, money.amountMinor());
        assertEquals(new BigDecimal("12.34"), money.asBigDecimal());
    }

    @Test
    void addRequiresMatchingCurrency() {
        Money left = Money.ofMinor(1000, CurrencyCode.SGD);
        Money right = Money.ofMinor(500, CurrencyCode.SGD);

        assertEquals(1500, left.add(right).amountMinor());

        Money otherCurrency = Money.ofMinor(100, CurrencyCode.USD);
        assertThrows(IllegalArgumentException.class, () -> left.add(otherCurrency));
    }

    @Test
    void multiplyAndApplyPercent() {
        Money stake = Money.ofMajor(new BigDecimal("5.00"), CurrencyCode.SGD);
        Money doubled = stake.multiply(2);
        assertEquals(1000, doubled.amountMinor());

        Percent commission = Percent.ofFraction(new BigDecimal("0.18"));
        Money result = stake.apply(commission, RoundingMode.HALF_UP);
        assertEquals(new BigDecimal("0.90"), result.asBigDecimal());
    }

    @Test
    void divideRoundsAccordingToCurrency() {
        Money amount = Money.ofMajor(new BigDecimal("10.00"), CurrencyCode.SGD);
        Money divided = amount.divide(3, RoundingMode.DOWN);
        assertEquals(new BigDecimal("3.33"), divided.asBigDecimal());
    }
}
