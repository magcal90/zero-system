package com.zero.wagering.application.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record TicketViewDto(
        String ticketId,
        String requestId,
        String correlationId,
        String accountId,
        String channel,
        String currency,
        Instant createdAt,
        String status,
        int acceptedCount,
        int rejectedCount,
        List<BetViewDto> acceptedBets) {

    public record BetViewDto(
            String betId,
            String poolId,
            String selectionType,
            List<Long> placeMasks,
            String selectionDisplay,
            BigDecimal betUnit,
            BigDecimal totalStake
    ) { }
}
