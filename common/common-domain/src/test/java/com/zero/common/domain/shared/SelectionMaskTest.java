package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SelectionMaskTest {

    @Test
    void togglesRunnersUsingBitOperations() {
        SelectionMask mask = SelectionMask.empty()
                .withRunner(new RunnerId(1))
                .withRunner(new RunnerId(5));

        assertTrue(mask.contains(new RunnerId(1)));
        assertTrue(mask.contains(new RunnerId(5)));
        assertFalse(mask.contains(new RunnerId(3)));

        SelectionMask removed = mask.withoutRunner(new RunnerId(1));
        assertFalse(removed.contains(new RunnerId(1)));
        assertEquals(1, removed.count());
    }

    @Test
    void parsesAndRendersHex() {
        SelectionMask mask = SelectionMask.fromHex("0x10");
        assertEquals("0x10", mask.toHexString());
        assertTrue(mask.contains(new RunnerId(5)));
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new RunnerId(0));
        assertThrows(IllegalArgumentException.class, () -> SelectionMask.of(-1));
        assertThrows(IllegalArgumentException.class, () -> SelectionMask.fromHex("10"));
    }
}
