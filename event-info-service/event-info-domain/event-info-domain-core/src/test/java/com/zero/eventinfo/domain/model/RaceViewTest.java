package com.zero.eventinfo.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RaceViewTest {

    @Test
    void raceTransitionsUpdatePhaseAndTimestamps() {
        UUID raceId = UUID.randomUUID();
        RaceView view = RaceView.schedule(
                raceId,
                UUID.randomUUID(),
                5,
                OffsetDateTime.of(2025, 3, 2, 10, 0, 0, 0, ZoneOffset.UTC),
                "Singapore Twilight",
                "Kranji",
                Instant.parse("2025-02-01T02:00:00Z"));

        view.applyRaceOpened(Instant.parse("2025-03-02T09:45:00Z"));
        view.applyRaceClosed(Instant.parse("2025-03-02T10:01:00Z"));
        view.applyRaceResult("1-2-3", Instant.parse("2025-03-02T10:05:00Z"));

        assertThat(view.phase()).isEqualTo(RacePhase.RESULTED);
        assertThat(view.openedAt()).contains(Instant.parse("2025-03-02T09:45:00Z"));
        assertThat(view.closedAt()).contains(Instant.parse("2025-03-02T10:01:00Z"));
        assertThat(view.officialOutcome()).contains("1-2-3");
    }

    @Test
    void poolTotalsAggregateStake() {
        RaceView view = RaceView.schedule(
                UUID.randomUUID(),
                UUID.randomUUID(),
                7,
                OffsetDateTime.now(ZoneOffset.UTC),
                null,
                null,
                Instant.parse("2025-02-01T05:00:00Z"));

        view.updatePoolTotals(UUID.randomUUID(), "WIN", 120_00L, Instant.parse("2025-02-02T01:00:00Z"));
        view.updatePoolTotals(UUID.randomUUID(), "PLACE", 80_00L, Instant.parse("2025-02-02T01:05:00Z"));

        assertThat(view.totalStakeCents()).isEqualTo(200_00L);
        assertThat(view.pools()).hasSize(2);
    }

    @Test
    void betSettlementAccumulatesPayouts() {
        RaceView view = RaceView.schedule(
                UUID.randomUUID(),
                UUID.randomUUID(),
                9,
                OffsetDateTime.now(ZoneOffset.UTC),
                null,
                null,
                Instant.parse("2025-02-01T05:00:00Z"));

        view.recordBetSettlement(500_00L, Instant.parse("2025-02-02T02:00:00Z"));
        view.recordBetSettlement(250_00L, Instant.parse("2025-02-02T02:15:00Z"));

        assertThat(view.totalPayoutCents()).isEqualTo(750_00L);
    }
}
