package com.zero.eventinfo.application.service;

import com.zero.eventinfo.application.port.in.command.BetSettledProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceCreatedProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceResultProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceStatusProjectionCommand;
import com.zero.eventinfo.application.port.in.command.WalletCreditProjectionCommand;
import com.zero.eventinfo.domain.model.RaceView;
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
