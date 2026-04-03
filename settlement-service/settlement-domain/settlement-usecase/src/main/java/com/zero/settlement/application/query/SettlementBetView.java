package com.zero.settlement.application.query;

import java.math.BigDecimal;
import java.time.Instant;

public record SettlementBetView(String betId,
                                 String status,
                                 BigDecimal payout,
                                 BigDecimal refund,
                                 Instant settledAt,
                                 String currency) {
}
