package com.zero.wagering.messaging.command;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Payload representation of a place-bet command received over Kafka.
 */
public record PlaceBetCommandMessage(
        String ticketId,
        String requestId,
        String correlationId,
        String accountId,
        String channel,
        String currency,
        List<BetEntryMessage> bets) {

    public record BetEntryMessage(
            String betId,
            String poolId,
            BigDecimal betUnit,
            BigDecimal baseStake,
            Integer combinationsCount,
            BigDecimal totalStake,
            BetSelectionMessage selection) {
    }

    public record BetSelectionMessage(
            BetPoolType poolType,
            SelectionFormat selectionFormat,
            List<Long> placeMasks,
            Integer lineCount,
            Map<String, Object> metadata) {
    }
}
