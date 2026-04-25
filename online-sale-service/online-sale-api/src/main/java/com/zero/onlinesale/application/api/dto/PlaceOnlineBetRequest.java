package com.zero.onlinesale.application.api.dto;

import com.zero.onlinesale.application.port.in.command.PlaceOnlineBetCommand;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public record PlaceOnlineBetRequest(
        String requestId,
        @NotBlank String customerId,
        @NotBlank String meetingId,
        @Min(1) int raceNo,
        @NotBlank String betType,
        @NotNull @Positive BigDecimal amount,
        @NotBlank String currency,
        @NotEmpty List<Integer> selections
) {

    public PlaceOnlineBetCommand toCommand(String fallbackRequestId) {
        String resolvedRequestId = (requestId != null && !requestId.isBlank()) ? requestId : fallbackRequestId;
        return new PlaceOnlineBetCommand(resolvedRequestId, customerId, meetingId, raceNo, betType, amount, currency, selections);
    }
}
