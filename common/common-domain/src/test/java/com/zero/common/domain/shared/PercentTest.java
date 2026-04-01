package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class PercentTest {

    @Test
    void createsFromFraction() {
        Percent percent = Percent.ofFraction(new BigDecimal("0.075"));
        assertThat(percent.asFraction()).isEqualTo(new BigDecimal("0.0750"));
        assertThat(percent.basisPoints()).isEqualTo(750);
    }

    @Test
    void rejectsNegativeFraction() {
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> Percent.ofFraction(new BigDecimal("-0.01")));
    }
}
