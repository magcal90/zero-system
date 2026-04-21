package com.zero.common.domain.shared;

/**
 * Stable identifier for wagering tickets (ULID/KSUID style string).
 */
public record TicketId(String value) {

    public TicketId {
        value = IdentifierUtils.normalize(value, "ticketId");
    }

    @Override
    @SuppressWarnings("NullableProblems")
    public String toString() {
        return value;
    }
}
