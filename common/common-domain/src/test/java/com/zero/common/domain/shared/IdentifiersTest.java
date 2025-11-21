package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class IdentifiersTest {

    @Test
    void normalizesAndValidatesIds() {
        TicketId ticketId = new TicketId("  tkt-123 ");
        AccountId accountId = new AccountId("acc-1");
        BetId betId = new BetId(ticketId, " bet-1 ");

        assertEquals("tkt-123", ticketId.value());
        assertEquals("acc-1", accountId.value());
        assertEquals("tkt-123:bet-1", betId.toString());

        assertThrows(IllegalArgumentException.class, () -> new TicketId("  "));
        assertThrows(IllegalArgumentException.class, () -> new BetId(ticketId, " "));
    }
}
