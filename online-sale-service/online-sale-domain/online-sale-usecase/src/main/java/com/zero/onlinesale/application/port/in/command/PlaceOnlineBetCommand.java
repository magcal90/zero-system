package com.zero.onlinesale.application.port.in.command;

import java.math.BigDecimal;
import java.util.List;

public record PlaceOnlineBetCommand(
        String requestId,
        String customerId,
        String meetingId,
        int raceNo,
        String betType,
        BigDecimal amount,
        String currency,
        List<Integer> selections
) {
}
