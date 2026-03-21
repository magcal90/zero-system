package com.zero.settlement.application.query;

import com.zero.settlement.dataaccess.BetSettlementEntity;
import com.zero.settlement.dataaccess.BetSettlementJpaRepository;
import com.zero.settlement.dataaccess.SettlementSummaryEntity;
import com.zero.settlement.dataaccess.SettlementSummaryJpaRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SettlementQueryServiceTest {

    private final SettlementSummaryJpaRepository summaryRepository = mock(SettlementSummaryJpaRepository.class);
    private final BetSettlementJpaRepository betSettlementRepository = mock(BetSettlementJpaRepository.class);
    private final SettlementQueryService service = new SettlementQueryService(summaryRepository, betSettlementRepository);

    @Test
    void mapsSummaryAndBetDetails() {
        SettlementSummaryEntity summary = mock(SettlementSummaryEntity.class);
        when(summary.getSettlementId()).thenReturn("sett-1");
        when(summary.getPoolId()).thenReturn("pool-9");
        when(summary.getTotalPayout()).thenReturn(new BigDecimal("120.50"));
        when(summary.getTotalBets()).thenReturn(3L);
        Instant completedAt = Instant.parse("2025-01-07T12:00:00Z");
        when(summary.getCompletedAt()).thenReturn(completedAt);
        when(summary.getCurrency()).thenReturn("HKD");

        BetSettlementEntity betEntity = mock(BetSettlementEntity.class);
        when(betEntity.getBetId()).thenReturn("bet-1");
        when(betEntity.getStatus()).thenReturn("WON");
        when(betEntity.getPayout()).thenReturn(new BigDecimal("80.30"));
        when(betEntity.getRefund()).thenReturn(BigDecimal.ZERO);
        when(betEntity.getSettledAt()).thenReturn(completedAt);
        when(betEntity.getCurrency()).thenReturn("HKD");

        when(summaryRepository.findTopByPoolIdOrderByCompletedAtDesc("pool-9")).thenReturn(Optional.of(summary));
        when(betSettlementRepository.findBySettlementIdOrderBySettledAtAsc("sett-1")).thenReturn(List.of(betEntity));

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
        when(summaryRepository.findById("missing")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getBySettlementId("missing"))
                .isInstanceOf(SettlementNotFoundException.class);
    }

    @Test
    void resolvesSettlementByBetId() {
        SettlementSummaryEntity summary = mock(SettlementSummaryEntity.class);
        when(summary.getSettlementId()).thenReturn("sett-22");
        when(summary.getPoolId()).thenReturn("pool-22");
        when(summary.getTotalPayout()).thenReturn(new BigDecimal("20.00"));
        when(summary.getTotalBets()).thenReturn(1L);
        Instant completedAt = Instant.parse("2025-01-07T12:00:00Z");
        when(summary.getCompletedAt()).thenReturn(completedAt);
        when(summary.getCurrency()).thenReturn("HKD");

        BetSettlementEntity locator = mock(BetSettlementEntity.class);
        when(locator.getSettlementId()).thenReturn("sett-22");
        BetSettlementEntity viewBet = mock(BetSettlementEntity.class);
        when(viewBet.getBetId()).thenReturn("bet-22");
        when(viewBet.getStatus()).thenReturn("WON");
        when(viewBet.getPayout()).thenReturn(new BigDecimal("20.00"));
        when(viewBet.getRefund()).thenReturn(BigDecimal.ZERO);
        when(viewBet.getSettledAt()).thenReturn(completedAt);
        when(viewBet.getCurrency()).thenReturn("HKD");

        when(betSettlementRepository.findTopByBetIdOrderBySettledAtDesc("bet-22")).thenReturn(Optional.of(locator));
        when(summaryRepository.findById("sett-22")).thenReturn(Optional.of(summary));
        when(betSettlementRepository.findBySettlementIdOrderBySettledAtAsc("sett-22")).thenReturn(List.of(viewBet));

        SettlementView view = service.getByBetId("bet-22");

        assertThat(view.settlementId()).isEqualTo("sett-22");
        assertThat(view.bets()).hasSize(1);
        assertThat(view.bets().getFirst().betId()).isEqualTo("bet-22");
    }
}
