package com.zero.wagering.application.web;

import com.zero.wagering.domain.application.service.TicketStatus;

import java.time.Instant;
import java.util.List;

public record PlaceBetResponseDto(
        String ticketId,
        String correlationId,
        Instant acceptedAt,
        TicketStatus status,
        int acceptedCount,
        int rejectedCount,
        List<AcceptedBetDto> acceptedBets) {
}
