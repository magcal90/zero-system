package com.zero.wagering.application.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record PlaceBetRequestDto(
        String ticketId,
        String requestId,
        String correlationId,
        @NotBlank String accountId,
        @NotBlank String channel,
        @NotBlank String currency,
        @NotEmpty @Valid List<BetEntryDto> bets) {
}
