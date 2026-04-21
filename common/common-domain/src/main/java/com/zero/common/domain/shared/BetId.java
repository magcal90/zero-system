package com.zero.common.domain.shared;

import java.util.Objects;

/**
 * Identifier for an individual bet, scoped by the originating ticket.
 */
public record BetId(TicketId ticketId, String betId) {

    public BetId {
        Objects.requireNonNull(ticketId, "ticketId");
        betId = IdentifierUtils.normalize(betId, "betId");
    }

    /**
     * Canonical string form combining ticket and bet identifiers.
     */
    public String compositeKey() {
        return ticketId.value() + ":" + betId;
    }

    public String value() {
        return betId;
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        return compositeKey();
    }
}
