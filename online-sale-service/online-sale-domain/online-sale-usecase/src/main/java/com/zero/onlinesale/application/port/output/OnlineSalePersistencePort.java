package com.zero.onlinesale.application.port.output;

import com.zero.onlinesale.application.port.in.command.PlaceOnlineBetCommand;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OnlineSalePersistencePort {

    OnlineSaleRecord savePlacedBet(PlaceOnlineBetCommand command);

    Optional<OnlineSaleRecord> findBySaleId(UUID saleId);

    Optional<OnlineSaleRecord> findByRequestId(String requestId);

    Optional<OnlineSaleRecord> findByCorrelationId(String correlationId);

    record OnlineSaleRecord(UUID saleId,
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
                            Instant acceptedAt) {
    }
}
