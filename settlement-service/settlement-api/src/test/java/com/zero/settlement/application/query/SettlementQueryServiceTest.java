package com.zero.settlement.application.query;

import com.zero.settlement.application.port.output.SettlementQueryReadPort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SettlementQueryServiceTest {

    private final SettlementQueryReadPort readPort = mock(SettlementQueryReadPort.class);
    private final SettlementQueryService service = new SettlementQueryService(readPort);

    @Test
    void mapsSummaryAndBetDetails() {
        Instant completedAt = Instant.parse("2025-01-07T12:00:00Z");
        SettlementView mapped = new SettlementView(
                "sett-1",
                "pool-9",
                new BigDecimal("120.50"),
                3L,
                completedAt,
                "HKD",
                List.of(new SettlementBetView(
                        "bet-1",
                        "WON",
                        new BigDecimal("80.30"),
                        BigDecimal.ZERO,
                        completedAt,
                        "HKD"))
        );
        when(readPort.findLatestByPoolId("pool-9")).thenReturn(mapped);

        SettlementView view = service.getByPoolId("pool-9");

        assertThat(view.settlementId()).isEqualTo("sett-1");
        assertThat(view.poolId()).isEqualTo("pool-9");
        assertThat(view.totalPayout()).isEqualByComparingTo("120.50");
        assertThat(view.completedAt()).isEqualTo(completedAt);
        assertThat(view.bets()).hasSize(1);
        SettlementBetView betView = view.bets().getFirst();
        assertThat(betView.betId()).isEqualTo("bet-1");
        assertThat(betView.status()).isEqualTo("WON");
    }

    @Test
    void throwsWhenSummaryMissing() {
        when(readPort.findBySettlementId("missing"))
                .thenThrow(new SettlementNotFoundException("missing"));
        assertThatThrownBy(() -> service.getBySettlementId("missing"))
                .isInstanceOf(SettlementNotFoundException.class);
    }

    @Test
    void resolvesSettlementByBetId() {
        Instant completedAt = Instant.parse("2025-01-07T12:00:00Z");
        SettlementView mapped = new SettlementView(
                "sett-22",
                "pool-22",
                new BigDecimal("20.00"),
                1L,
                completedAt,
                "HKD",
                List.of(new SettlementBetView(
                        "bet-22",
                        "WON",
                        new BigDecimal("20.00"),
                        BigDecimal.ZERO,
                        completedAt,
                        "HKD"))
        );
        when(readPort.findByBetId("bet-22")).thenReturn(mapped);

        SettlementView view = service.getByBetId("bet-22");

        assertThat(view.settlementId()).isEqualTo("sett-22");
        assertThat(view.bets()).hasSize(1);
        assertThat(view.bets().getFirst().betId()).isEqualTo("bet-22");
    }

    @Test
    void resolvesSettlementByCorrelationId() {
        Instant completedAt = Instant.parse("2025-01-07T12:00:00Z");
        SettlementView mapped = new SettlementView(
                "sett-corr-1",
                "pool-corr-1",
                new BigDecimal("20.00"),
                1L,
                completedAt,
                "HKD",
                List.of(new SettlementBetView(
                        "bet-corr-1",
                        "WON",
                        new BigDecimal("20.00"),
                        BigDecimal.ZERO,
                        completedAt,
                        "HKD"))
        );
        when(readPort.findByCorrelationId("online-sale-req-corr-1")).thenReturn(mapped);

        SettlementView view = service.getByCorrelationId("online-sale-req-corr-1");

        assertThat(view.settlementId()).isEqualTo("sett-corr-1");
        assertThat(view.bets()).hasSize(1);
        assertThat(view.bets().getFirst().betId()).isEqualTo("bet-corr-1");
    }

    @Test
    void resolvesSettlementByRequestIdAlias() {
        Instant completedAt = Instant.parse("2025-01-07T12:00:00Z");
        SettlementView mapped = new SettlementView(
                "sett-req-1",
                "pool-req-1",
                new BigDecimal("50.00"),
                1L,
                completedAt,
                "HKD",
                List.of()
        );
        when(readPort.findByCorrelationId("online-sale-req-1")).thenReturn(mapped);

        SettlementView view = service.getByRequestId("online-sale-req-1");

        assertThat(view.settlementId()).isEqualTo("sett-req-1");
    }
}
