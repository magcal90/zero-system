package com.zero.eventinfo.application.service;

import com.zero.eventinfo.application.port.in.command.BetSettledProjectionCommand;
import com.zero.eventinfo.application.port.in.command.BetRegisteredProjectionCommand;
import com.zero.eventinfo.application.port.in.command.DividendDeclaredProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceCreatedProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceResultProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceStatusProjectionCommand;
import com.zero.eventinfo.application.port.in.command.SettlementCompletedProjectionCommand;
import com.zero.eventinfo.application.port.in.command.WalletCreditProjectionCommand;
import com.zero.eventinfo.application.port.in.command.PoolTotalsProjectionCommand;
import com.zero.eventinfo.domain.model.RaceView;
import com.zero.eventinfo.domain.model.SelectionRef;
import com.zero.eventinfo.domain.spi.RaceViewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RaceProjectionServiceTest {

    private InMemoryRaceViewRepository repository;
    private RaceProjectionService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRaceViewRepository();
        service = new RaceProjectionService(repository);
    }

    @Test
    void createsRaceProjectionFromLifecycleEvents() {
        UUID raceId = UUID.randomUUID();
        RaceCreatedProjectionCommand created = new RaceCreatedProjectionCommand(
                raceId,
                UUID.randomUUID(),
                3,
                OffsetDateTime.of(2025, 4, 10, 9, 0, 0, 0, ZoneOffset.UTC),
                "Friday Night",
                "Kranji",
                Instant.parse("2025-03-01T01:00:00Z"));

        service.onRaceCreated(created);
        service.onRaceOpened(new RaceStatusProjectionCommand(
                raceId,
                created.meetingId(),
                created.raceNumber(),
                created.scheduledStartTime(),
                created.meetingName(),
                created.venue(),
                Instant.parse("2025-04-10T08:50:00Z")));
        service.onRaceClosed(new RaceStatusProjectionCommand(
                raceId,
                created.meetingId(),
                created.raceNumber(),
                created.scheduledStartTime(),
                created.meetingName(),
                created.venue(),
                Instant.parse("2025-04-10T09:05:00Z")));
        service.onRaceResult(new RaceResultProjectionCommand(
                raceId,
                "1-3-6",
                Instant.parse("2025-04-10T09:10:00Z")));
        service.onBetSettled(new BetSettledProjectionCommand(raceId, 250_00L, Instant.parse("2025-04-10T09:20:00Z")));
        service.onWalletCredit(new WalletCreditProjectionCommand(raceId, 250_00L, Instant.parse("2025-04-10T09:25:00Z")));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.phase()).isEqualTo(com.zero.eventinfo.domain.model.RacePhase.RESULTED);
        assertThat(view.totalPayoutCents()).isEqualTo(250_00L);
        assertThat(view.totalWalletCreditsCents()).isEqualTo(250_00L);
        assertThat(view.officialOutcome()).contains("1-3-6");
    }

    @Test
    void settlementCompletionIsReplaySafePerPool() {
        UUID raceId = UUID.randomUUID();
        UUID poolId = UUID.randomUUID();
        UUID meetingId = UUID.randomUUID();

        service.onRaceCreated(new RaceCreatedProjectionCommand(
                raceId,
                meetingId,
                1,
                OffsetDateTime.of(2025, 4, 10, 9, 0, 0, 0, ZoneOffset.UTC),
                "Meeting",
                "Venue",
                Instant.parse("2025-03-01T01:00:00Z")));
        service.onPoolTotalsUpdated(new PoolTotalsProjectionCommand(
                raceId,
                poolId,
                "WIN",
                100_00L,
                Instant.parse("2025-04-10T09:01:00Z")));

        SettlementCompletedProjectionCommand completed = new SettlementCompletedProjectionCommand(
                poolId,
                250_00L,
                Instant.parse("2025-04-10T09:10:00Z"));

        service.onSettlementCompleted(completed);
        service.onSettlementCompleted(completed);

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.totalPayoutCents()).isEqualTo(250_00L);
    }

    @Test
    void recordsSelectionTotalsFromBetRegisteredProjection() {
        UUID raceId = UUID.randomUUID();
        UUID poolId = UUID.randomUUID();
        UUID meetingId = UUID.randomUUID();

        service.onRaceCreated(new RaceCreatedProjectionCommand(
                raceId,
                meetingId,
                1,
                OffsetDateTime.of(2025, 4, 10, 9, 0, 0, 0, ZoneOffset.UTC),
                "Meeting",
                "Venue",
                Instant.parse("2025-03-01T01:00:00Z")));
        service.onPoolTotalsUpdated(new PoolTotalsProjectionCommand(
                raceId,
                poolId,
                "FORECAST",
                0L,
                Instant.parse("2025-04-10T09:01:00Z")));

        service.onBetRegistered(new BetRegisteredProjectionCommand(
                poolId,
                30_00L,
                "FORECAST:1,2",
                10_00L,
                Instant.parse("2025-04-10T09:02:00Z")));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.pool(poolId).selectionTotalsCents())
                .containsEntry("FORECAST:1,2", 10_00L);
        assertThat(view.pool(poolId).selectionRefTotalsCents())
                .containsEntry(new SelectionRef(3L, 0L, 0L, 0L, false), 10_00L);
        assertThat(view.totalStakeCents()).isEqualTo(30_00L);
    }

    @Test
    void derivesSelectionDisplayFromMasksWhenSelectionKeyIsAbsent() {
        UUID raceId = UUID.randomUUID();
        UUID poolId = UUID.randomUUID();
        UUID meetingId = UUID.randomUUID();

        service.onRaceCreated(new RaceCreatedProjectionCommand(
                raceId,
                meetingId,
                1,
                OffsetDateTime.of(2025, 4, 10, 9, 0, 0, 0, ZoneOffset.UTC),
                "Meeting",
                "Venue",
                Instant.parse("2025-03-01T01:00:00Z")));
        service.onPoolTotalsUpdated(new PoolTotalsProjectionCommand(
                raceId,
                poolId,
                "TIERCE",
                0L,
                Instant.parse("2025-04-10T09:01:00Z")));

        service.onBetRegistered(new BetRegisteredProjectionCommand(
                poolId,
                60_00L,
                null,
                1L,
                4L,
                2L,
                0L,
                10_00L,
                Instant.parse("2025-04-10T09:02:00Z")));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.pool(poolId).selectionTotalsCents())
                .containsEntry("TIERCE:1-3-2", 10_00L);
        assertThat(view.pool(poolId).selectionRefTotalsCents())
                .containsEntry(new SelectionRef(1L, 4L, 2L, 0L, true), 10_00L);
    }

    @Test
    void keepsLatestDividendByDeclaredTimestamp() {
        UUID raceId = UUID.randomUUID();
        UUID poolId = UUID.randomUUID();
        UUID meetingId = UUID.randomUUID();

        service.onRaceCreated(new RaceCreatedProjectionCommand(
                raceId,
                meetingId,
                1,
                OffsetDateTime.of(2025, 4, 10, 9, 0, 0, 0, ZoneOffset.UTC),
                "Meeting",
                "Venue",
                Instant.parse("2025-03-01T01:00:00Z")));
        service.onPoolTotalsUpdated(new PoolTotalsProjectionCommand(
                raceId,
                poolId,
                "WIN",
                100_00L,
                Instant.parse("2025-04-10T09:01:00Z")));

        service.onDividendDeclared(new DividendDeclaredProjectionCommand(
                raceId,
                poolId,
                123_40L,
                Instant.parse("2025-04-10T09:20:00Z")));
        service.onDividendDeclared(new DividendDeclaredProjectionCommand(
                raceId,
                poolId,
                111_10L,
                Instant.parse("2025-04-10T09:10:00Z")));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.pool(poolId).declaredDividendCents()).isEqualTo(123_40L);
    }

    @Test
    void ignoresOutOfOrderOlderRaceResultUpdates() {
        UUID raceId = UUID.randomUUID();
        UUID meetingId = UUID.randomUUID();
        OffsetDateTime start = OffsetDateTime.of(2025, 4, 10, 9, 0, 0, 0, ZoneOffset.UTC);

        service.onRaceCreated(new RaceCreatedProjectionCommand(
                raceId,
                meetingId,
                1,
                start,
                "Meeting",
                "Venue",
                Instant.parse("2025-03-01T01:00:00Z")));
        service.onRaceOpened(new RaceStatusProjectionCommand(
                raceId,
                meetingId,
                1,
                start,
                "Meeting",
                "Venue",
                Instant.parse("2025-04-10T08:50:00Z")));
        service.onRaceClosed(new RaceStatusProjectionCommand(
                raceId,
                meetingId,
                1,
                start,
                "Meeting",
                "Venue",
                Instant.parse("2025-04-10T09:05:00Z")));

        service.onRaceResult(new RaceResultProjectionCommand(
                raceId,
                "2-3-4",
                Instant.parse("2025-04-10T09:20:00Z")));
        service.onRaceResult(new RaceResultProjectionCommand(
                raceId,
                "1-3-4",
                Instant.parse("2025-04-10T09:10:00Z")));

        RaceView view = repository.findById(raceId).orElseThrow();
        assertThat(view.officialOutcome()).contains("2-3-4");
        assertThat(view.resultPublishedAt()).contains(Instant.parse("2025-04-10T09:20:00Z"));
    }

    private static final class InMemoryRaceViewRepository implements RaceViewRepository {

        private final Map<UUID, RaceView> store = new HashMap<>();

        @Override
        public RaceView save(RaceView raceView) {
            store.put(raceView.raceId(), raceView);
            return raceView;
        }

        @Override
        public Optional<RaceView> findById(UUID raceId) {
            return Optional.ofNullable(store.get(raceId));
        }

        @Override
        public Optional<RaceView> findByPoolId(UUID poolId) {
            return store.values().stream()
                    .filter(view -> view.pool(poolId) != null)
                    .findFirst();
        }

        @Override
        public List<RaceView> findByMeeting(UUID meetingId) {
            return new ArrayList<>();
        }

        @Override
        public List<RaceView> findUpcoming(OffsetDateTime from, OffsetDateTime to) {
            return new ArrayList<>();
        }

        @Override
        public List<RaceView> findByPhase(com.zero.eventinfo.domain.model.RacePhase phase) {
            return new ArrayList<>();
        }
    }
}
