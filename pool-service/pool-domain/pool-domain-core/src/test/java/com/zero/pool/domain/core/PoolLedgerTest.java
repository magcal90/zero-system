package com.zero.pool.domain.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PoolLedgerTest {

    @Test
    void recordsStakePerSelection() {
        PoolLedger ledger = PoolLedger.create("pool-1", "WIN");

        PoolSnapshot snapshot = ledger.recordStake(3, BigDecimal.TEN, "hkd", Instant.parse("2025-01-01T00:00:00Z"));

        assertThat(snapshot.totalStake()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(snapshot.selectionTotals()).containsEntry("3", BigDecimal.TEN);
        assertThat(snapshot.currency()).isEqualTo("HKD");
        assertThat(snapshot.totalBets()).isEqualTo(1);
        assertThat(snapshot.updatedAt()).isEqualTo(Instant.parse("2025-01-01T00:00:00Z"));
    }

    @Test
    void restoreAndRecord() {
        PoolLedger ledger = PoolLedger.restore(
                "pool-1",
                "WIN",
                BigDecimal.valueOf(50),
                Map.of("5", BigDecimal.valueOf(50)),
                Map.of(),
                4L,
                PoolStatus.ACTIVE,
                "race-1",
                "HKD",
                new BigDecimal("0.15"),
                Instant.parse("2025-01-01T00:00:00Z"),
                null
        );

        PoolSnapshot snapshot = ledger.recordStake(7, BigDecimal.valueOf(25), null, Instant.parse("2025-01-01T00:10:00Z"));

        assertThat(snapshot.totalStake()).isEqualByComparingTo(BigDecimal.valueOf(75));
        assertThat(snapshot.selectionTotals()).containsEntry("5", BigDecimal.valueOf(50));
        assertThat(snapshot.selectionTotals()).containsEntry("7", BigDecimal.valueOf(25));
        assertThat(snapshot.totalBets()).isEqualTo(5);
    }
}
