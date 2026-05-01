package com.zero.onlinesale.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OnlineSaleReceipt(
        UUID saleId,
        String requestId,
        String correlationId,
        String customerId,
        String meetingId,
        int raceNo,
        String betType,
        BigDecimal amount,
        String currency,
        List<Integer> selections,
        String status,
        Instant acceptedAt
) {
}
