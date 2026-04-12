package com.zero.event.application.api;

import com.zero.event.application.api.dto.CancelRaceRequest;
import com.zero.event.application.api.dto.CloseRaceRequest;
import com.zero.event.application.api.dto.CreateRaceRequest;
import com.zero.event.application.api.dto.OpenRaceRequest;
import com.zero.event.application.api.dto.PublishRaceResultRequest;
import com.zero.event.application.api.dto.RaceResponse;
import com.zero.event.application.port.in.command.CancelRaceCommand;
import com.zero.event.application.port.in.command.CloseRaceCommand;
import com.zero.event.application.port.in.command.CreateRaceCommand;
import com.zero.event.application.port.in.command.OpenRaceCommand;
import com.zero.event.application.port.in.command.PublishRaceResultCommand;
import com.zero.event.application.service.RaceLifecycleService;
import com.zero.event.domain.model.Pool;
import com.zero.event.domain.model.Race;
import com.zero.event.domain.model.RaceResult;
import com.zero.event.domain.model.RaceStatus;
import com.zero.event.domain.spi.RaceRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RaceControllerTest {

    @Test
    void createRaceDelegatesToService() {
        Race race = sampleRace();
        StubRaceLifecycleService lifecycleService = new StubRaceLifecycleService(race);
        RaceController controller = new RaceController(lifecycleService);

        CreateRaceRequest request = new CreateRaceRequest(
                race.raceId(),
                race.meetingId(),
                race.raceNumber(),
                race.scheduledStartTime(),
                race.meetingName().orElse(null),
                race.venue().orElse(null),
                List.of(new CreateRaceRequest.PoolDto(UUID.randomUUID(), "WIN")),
                race.createdAt(),
                "corr",
                "cause"
        );

        RaceResponse response = controller.createRace(request).getBody();

        assertThat(response).isNotNull();
        assertThat(response.raceId()).isEqualTo(race.raceId());
        assertThat(lifecycleService.lastCreateCommand).isNotNull();
        assertThat(lifecycleService.lastCreateCommand.correlationId()).isEqualTo("corr");
    }

    @Test
    void openRaceDelegates() {
        Race race = sampleRaceWithStatus(RaceStatus.OPEN);
        StubRaceLifecycleService lifecycleService = new StubRaceLifecycleService(race);
        RaceController controller = new RaceController(lifecycleService);

        OpenRaceRequest request = new OpenRaceRequest(Instant.now(), "corr", "cause");
        RaceResponse response = controller.openRace(race.raceId(), request);

        assertThat(response.status()).isEqualTo(RaceStatus.OPEN.name());
        assertThat(lifecycleService.lastOpenCommand).isNotNull();
        assertThat(lifecycleService.lastOpenCommand.correlationId()).isEqualTo("corr");
    }

    @Test
    void closeRaceDelegates() {
        Race race = sampleRaceWithStatus(RaceStatus.CLOSED);
        StubRaceLifecycleService lifecycleService = new StubRaceLifecycleService(race);
        RaceController controller = new RaceController(lifecycleService);

        CloseRaceRequest request = new CloseRaceRequest(Instant.now(), "corr", "cause");
        RaceResponse response = controller.closeRace(race.raceId(), request);

        assertThat(response.status()).isEqualTo(RaceStatus.CLOSED.name());
        assertThat(lifecycleService.lastCloseCommand).isNotNull();
    }

    @Test
    void publishResultDelegates() {
        Race race = sampleRaceWithStatus(RaceStatus.RESULTED);
        StubRaceLifecycleService lifecycleService = new StubRaceLifecycleService(race);
        RaceController controller = new RaceController(lifecycleService);

        PublishRaceResultRequest request = new PublishRaceResultRequest("1-2-3", Instant.now(), "Stewards", null, "corr", "cause");
        RaceResponse response = controller.publishResult(race.raceId(), request);

        assertThat(response.status()).isEqualTo(RaceStatus.RESULTED.name());
        assertThat(lifecycleService.lastPublishCommand).isNotNull();
        assertThat(lifecycleService.lastPublishCommand.officialOutcome()).isEqualTo("1-2-3");
    }

    @Test
    void cancelRaceDelegates() {
        Race race = sampleRaceWithStatus(RaceStatus.CANCELLED);
        StubRaceLifecycleService lifecycleService = new StubRaceLifecycleService(race);
        RaceController controller = new RaceController(lifecycleService);

        CancelRaceRequest request = new CancelRaceRequest("Rain", Instant.now(), "corr", "cause");
        RaceResponse response = controller.cancelRace(race.raceId(), request);

        assertThat(response.status()).isEqualTo(RaceStatus.CANCELLED.name());
        assertThat(lifecycleService.lastCancelCommand).isNotNull();
        assertThat(lifecycleService.lastCancelCommand.reason()).isEqualTo("Rain");
    }

    private Race sampleRace() {
        return sampleRaceWithStatus(RaceStatus.SCHEDULED);
    }

    private Race sampleRaceWithStatus(RaceStatus status) {
        Race race = Race.schedule(
                UUID.randomUUID(),
                UUID.randomUUID(),
                1,
                OffsetDateTime.now(ZoneOffset.UTC).plusHours(2),
                "Feature Meeting",
                "Kranji",
                List.of(Pool.draft(UUID.randomUUID(), "WIN")),
                Instant.now(),
                new com.zero.event.domain.model.LifecycleMetadata("corr", "cause")
        );
        race.pullDomainEvents();
        switch (status) {
            case OPEN -> race.open(Instant.now(), RaceLifecycleServiceTestHelper.metadata());
            case CLOSED -> {
                race.open(Instant.now(), RaceLifecycleServiceTestHelper.metadata());
                race.close(Instant.now(), RaceLifecycleServiceTestHelper.metadata());
            }
            case RESULTED -> {
                race.open(Instant.now(), RaceLifecycleServiceTestHelper.metadata());
                race.close(Instant.now(), RaceLifecycleServiceTestHelper.metadata());
                race.publishResult(new RaceResult("1-2-3", Instant.now(), null, null), RaceLifecycleServiceTestHelper.metadata());
            }
            case CANCELLED -> race.cancel("Rain", Instant.now(), RaceLifecycleServiceTestHelper.metadata());
            default -> { }
        }
        race.pullDomainEvents();
        return race;
    }

    private static final class StubRaceLifecycleService extends RaceLifecycleService {
        private CreateRaceCommand lastCreateCommand;
        private OpenRaceCommand lastOpenCommand;
        private CloseRaceCommand lastCloseCommand;
        private PublishRaceResultCommand lastPublishCommand;
        private CancelRaceCommand lastCancelCommand;
        private final Race raceToReturn;

        StubRaceLifecycleService(Race raceToReturn) {
            super(new NoOpRaceRepository(), events -> {});
            this.raceToReturn = raceToReturn;
        }

        @Override
        public Race createRace(CreateRaceCommand command) {
            this.lastCreateCommand = command;
            return raceToReturn;
        }

        @Override
        public Race openRace(OpenRaceCommand command) {
            this.lastOpenCommand = command;
            return raceToReturn;
        }

        @Override
        public Race closeRace(CloseRaceCommand command) {
            this.lastCloseCommand = command;
            return raceToReturn;
        }

        @Override
        public Race publishResult(PublishRaceResultCommand command) {
            this.lastPublishCommand = command;
            return raceToReturn;
        }

        @Override
        public Race cancelRace(CancelRaceCommand command) {
            this.lastCancelCommand = command;
            return raceToReturn;
        }

        @Override
        public Race getRace(UUID raceId) {
            return raceToReturn;
        }
    }

    private static final class NoOpRaceRepository implements RaceRepository {
        @Override
        public Race save(Race race) {
            return race;
        }

        @Override
        public Optional<Race> findById(UUID raceId) {
            return Optional.ofNullable(null);
        }

        @Override
        public boolean existsByMeetingAndNumber(UUID meetingId, int raceNumber) {
            return false;
        }

        @Override
        public List<Race> findScheduledBetween(UUID meetingId, int fromRaceNumber, int toRaceNumber) {
            return new ArrayList<>();
        }
    }

    private static final class RaceLifecycleServiceTestHelper {
        static com.zero.event.domain.model.LifecycleMetadata metadata() {
            return new com.zero.event.domain.model.LifecycleMetadata("corr", "cause");
        }
    }
}
