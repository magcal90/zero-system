package com.zero.event.application.service;

import com.zero.event.application.port.in.command.CreateRaceCommand;
import com.zero.event.application.port.in.command.OpenRaceCommand;
import com.zero.event.application.port.output.RaceEventPublisher;
import com.zero.event.domain.event.RaceDomainEvent;
import com.zero.event.domain.model.LifecycleMetadata;
import com.zero.event.domain.model.Pool;
import com.zero.event.domain.model.Race;
import com.zero.event.domain.model.RaceLifecycleException;
import com.zero.event.domain.model.RaceNotFoundException;
import com.zero.event.domain.spi.RaceRepository;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RaceLifecycleServiceTest {

    private InMemoryRaceRepository raceRepository;
    private RecordingRaceEventPublisher raceEventPublisher;
    private RaceLifecycleService service;

    @BeforeEach
    void setUp() {
        raceRepository = new InMemoryRaceRepository();
        raceEventPublisher = new RecordingRaceEventPublisher();
        service = new RaceLifecycleService(raceRepository, raceEventPublisher);
    }

    @Test
    void createRacePersistsAndPublishesEvents() {
        UUID meetingId = UUID.randomUUID();
        CreateRaceCommand command = new CreateRaceCommand(
                null,
                meetingId,
                1,
                OffsetDateTime.now(ZoneOffset.UTC).plusHours(2),
                "Feature Meeting",
                "Kranji",
                List.of(new CreateRaceCommand.PoolDefinition(UUID.randomUUID(), "WIN")),
                Instant.parse("2025-02-01T00:00:00Z"),
                null,
                null
        );

        Race race = service.createRace(command);

        assertThat(raceRepository.findById(race.raceId())).contains(race);
        assertThat(raceEventPublisher.eventsPublished).isNotEmpty();
    }

    @Test
    void createRaceRejectsDuplicates() {
        UUID meetingId = UUID.randomUUID();
        raceRepository.setDuplicateExists(true);
        CreateRaceCommand command = new CreateRaceCommand(
                null,
                meetingId,
                5,
                OffsetDateTime.now(ZoneOffset.UTC).plusDays(1),
                null,
                null,
                List.of(),
                Instant.now(),
                null,
                null
        );

        assertThatThrownBy(() -> service.createRace(command))
                .isInstanceOf(RaceLifecycleException.class);
    }

    @Test
    void openRaceLoadsExistingAggregate() {
        Race race = persistedRace();
        raceRepository.save(race);

        Race updated = service.openRace(new OpenRaceCommand(race.raceId(), Instant.now(), null, null));

        assertThat(updated.status().name()).isEqualTo("OPEN");
        assertThat(raceEventPublisher.eventsPublished).isNotEmpty();
    }

    @Test
    void missingRaceThrowsNotFound() {
        UUID raceId = UUID.randomUUID();
        assertThatThrownBy(() -> service.openRace(new OpenRaceCommand(raceId, Instant.now(), null, null)))
                .isInstanceOf(RaceNotFoundException.class);
    }

    private Race persistedRace() {
        Race race = Race.schedule(
                UUID.randomUUID(),
                UUID.randomUUID(),
                2,
                OffsetDateTime.now(ZoneOffset.UTC).plusDays(1),
                "Feature Meeting",
                "Kranji",
                List.of(Pool.draft(UUID.randomUUID(), "WIN")),
                Instant.now(),
                LifecycleMetadata.empty()
        );
        race.pullDomainEvents();
        return race;
    }

    private static final class InMemoryRaceRepository implements RaceRepository {
        private final Map<UUID, Race> store = new HashMap<>();
        private boolean duplicateExists;

        void setDuplicateExists(boolean duplicateExists) {
            this.duplicateExists = duplicateExists;
        }

        @Override
        public Race save(Race race) {
            store.put(race.raceId(), race);
            return race;
        }

        @Override
        public Optional<Race> findById(UUID raceId) {
            return Optional.ofNullable(store.get(raceId));
        }

        @Override
        public boolean existsByMeetingAndNumber(UUID meetingId, int raceNumber) {
            if (duplicateExists) {
                return true;
            }
            return store.values().stream()
                    .anyMatch(race -> race.meetingId().equals(meetingId) && race.raceNumber() == raceNumber);
        }

        @Override
        public List<Race> findScheduledBetween(UUID meetingId, int fromRaceNumber, int toRaceNumber) {
            return new ArrayList<>();
        }
    }

    private static final class RecordingRaceEventPublisher implements RaceEventPublisher {
        private final List<List<RaceDomainEvent>> eventsPublished = new ArrayList<>();

        @Override
        public void publishAll(List<RaceDomainEvent> events) {
            if (!events.isEmpty()) {
                eventsPublished.add(List.copyOf(events));
            }
        }
    }
}
