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

        PoolSnapshot snapshot = ledger.recordStake("[1]", BigDecimal.TEN);

        assertThat(snapshot.totalStake()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(snapshot.selectionTotals()).containsEntry("[1]", BigDecimal.TEN);
        assertThat(snapshot.updatedAt()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void restoreAndRecord() {
        PoolLedger ledger = PoolLedger.restore(
                "pool-1",
                "WIN",
                BigDecimal.valueOf(50),
                Map.of("[2]", BigDecimal.valueOf(50)),
                Instant.parse("2025-01-01T00:00:00Z")
        );

        PoolSnapshot snapshot = ledger.recordStake("[3]", BigDecimal.valueOf(25));

        assertThat(snapshot.totalStake()).isEqualByComparingTo(BigDecimal.valueOf(75));
        assertThat(snapshot.selectionTotals()).containsEntry("[2]", BigDecimal.valueOf(50));
        assertThat(snapshot.selectionTotals()).containsEntry("[3]", BigDecimal.valueOf(25));
    }
}
