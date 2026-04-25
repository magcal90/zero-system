package com.zero.common.domain.events.bets;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Payload for an online-sale initiated bet placement command routed to wagering.
 */
public record OnlineSaleBetPlacementRequestedData(String saleId,
                                                  String requestId,
                                                  String customerId,
                                                  String meetingId,
                                                  int raceNo,
                                                  String betType,
                                                  BigDecimal amount,
                                                  String currency,
                                                  List<Integer> selections,
                                                  String status,
                                                  Instant acceptedAt) {

    public OnlineSaleBetPlacementRequestedData {
        Objects.requireNonNull(saleId, "saleId");
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(meetingId, "meetingId");
        Objects.requireNonNull(betType, "betType");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(selections, "selections");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(acceptedAt, "acceptedAt");
        if (raceNo <= 0) {
            throw new IllegalArgumentException("raceNo must be positive");
        }
    }
}
