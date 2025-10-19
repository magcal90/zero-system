package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class PercentTest {

    @Test
    void createsFromFraction() {
        Percent percent = Percent.ofFraction(new BigDecimal("0.075"));
        assertEquals(new BigDecimal("0.0750"), percent.asFraction());
        assertEquals(750, percent.basisPoints());
    }

    @Test
    void rejectsNegativeFraction() {
        assertThrows(IllegalArgumentException.class, () -> Percent.ofFraction(new BigDecimal("-0.01")));
    }
}
