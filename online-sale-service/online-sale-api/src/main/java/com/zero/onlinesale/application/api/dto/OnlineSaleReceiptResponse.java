package com.zero.onlinesale.application.api.dto;

import com.zero.onlinesale.domain.model.OnlineSaleReceipt;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OnlineSaleReceiptResponse(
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

    public static OnlineSaleReceiptResponse from(OnlineSaleReceipt receipt) {
        return new OnlineSaleReceiptResponse(
                receipt.saleId(),
                receipt.requestId(),
                receipt.correlationId(),
                receipt.customerId(),
                receipt.meetingId(),
                receipt.raceNo(),
                receipt.betType(),
                receipt.amount(),
                receipt.currency(),
                receipt.selections(),
                receipt.status(),
                receipt.acceptedAt()
        );
    }
}
