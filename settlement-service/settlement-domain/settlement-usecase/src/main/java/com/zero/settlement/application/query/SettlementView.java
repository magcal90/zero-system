package com.zero.settlement.application.query;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SettlementView(String settlementId,
                              String poolId,
                              BigDecimal totalPayout,
                              Long totalBets,
                              Instant completedAt,
                              String currency,
                              List<SettlementBetView> bets) {
}
