package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class SelectionMaskTest {

    @Test
    void togglesRunnersUsingBitOperations() {
        SelectionMask mask = SelectionMask.empty()
                .withRunner(new RunnerId(1))
                .withRunner(new RunnerId(5));

        assertThat(mask.contains(new RunnerId(1))).isTrue();
        assertThat(mask.contains(new RunnerId(5))).isTrue();
        assertThat(mask.contains(new RunnerId(3))).isFalse();

        SelectionMask removed = mask.withoutRunner(new RunnerId(1));
        assertThat(removed.contains(new RunnerId(1))).isFalse();
        assertThat(removed.count()).isEqualTo(1);
    }

    @Test
    void parsesAndRendersHex() {
        SelectionMask mask = SelectionMask.fromHex("0x10");
        assertThat(mask.toHexString()).isEqualTo("0x10");
        assertThat(mask.contains(new RunnerId(5))).isTrue();
    }

    @Test
    void rejectsInvalidValues() {
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new RunnerId(0));
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> SelectionMask.of(-1));
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> SelectionMask.fromHex("10"));
    }
}
