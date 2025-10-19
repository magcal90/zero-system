package com.zero.common.domain.events.ticket;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Event payload emitted whenever a wagering ticket changes status.
 */
public record TicketUpdatedData(
        String ticketId,
        String accountId,
        String status,
        BigDecimal refundAmount,
        String currency,
        Instant updatedAt,
        String reasonCode) {

    public TicketUpdatedData {
        if (ticketId == null || ticketId.isBlank()) {
            throw new IllegalArgumentException("ticketId must be provided");
        }
        if (status == null || status.isBlank()) {
            throw new IllegalArgumentException("status must be provided");
        }
        if (refundAmount != null && refundAmount.signum() < 0) {
            throw new IllegalArgumentException("refundAmount must be positive when provided");
        }
        if (currency != null && currency.length() != 3) {
            throw new IllegalArgumentException("currency must be a 3-letter ISO code when provided");
        }
    }
}
