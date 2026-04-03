package com.zero.common.domain.shared;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class IdentifiersTest {

    @Test
    void normalizesAndValidatesIds() {
        TicketId ticketId = new TicketId("  tkt-123 ");
        AccountId accountId = new AccountId("acc-1");
        BetId betId = new BetId(ticketId, " bet-1 ");

        assertThat(ticketId.value()).isEqualTo("tkt-123");
        assertThat(accountId.value()).isEqualTo("acc-1");
        assertThat(betId.toString()).isEqualTo("tkt-123:bet-1");

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new TicketId("  "));
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new BetId(ticketId, " "));
    }
}
