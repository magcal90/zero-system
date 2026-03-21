package com.zero.wagering.application.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record WageringBetTransactionHistoryResponse(
        PageMetadata page,
        List<BetTransactionView> transactions) {

    public record PageMetadata(int page, int size, long totalTickets, boolean hasNext) {
    }

    public record BetTransactionView(
            String ticketId,
            String requestId,
            String correlationId,
            String accountId,
            Instant ticketCreatedAt,
            String betId,
            String poolId,
            String status,
            BigDecimal totalStake) {
    }
}
