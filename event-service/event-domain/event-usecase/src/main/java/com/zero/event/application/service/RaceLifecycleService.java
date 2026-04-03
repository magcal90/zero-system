package com.zero.event.application.service;

import com.zero.event.application.port.in.command.CancelRaceCommand;
import com.zero.event.application.port.in.command.CloseRaceCommand;
import com.zero.event.application.port.in.command.CreateRaceCommand;
import com.zero.event.application.port.in.command.OpenRaceCommand;
import com.zero.event.application.port.in.command.PublishRaceResultCommand;
import com.zero.event.application.port.output.RaceEventPublisher;
import com.zero.event.domain.event.RaceDomainEvent;
import com.zero.event.domain.model.Pool;
import com.zero.event.domain.model.Race;
import com.zero.event.domain.model.RaceNotFoundException;
import com.zero.event.domain.model.RaceResult;
import com.zero.event.domain.model.RaceLifecycleException;
import com.zero.event.domain.spi.RaceRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service that orchestrates race lifecycle transitions and bridges
 * domain logic to persistence and messaging adapters.
 */
public class RaceLifecycleService {

    private final RaceRepository raceRepository;
    private final RaceEventPublisher eventPublisher;

    public RaceLifecycleService(RaceRepository raceRepository, RaceEventPublisher eventPublisher) {
        this.raceRepository = Objects.requireNonNull(raceRepository, "raceRepository must not be null");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher must not be null");
    }

    public Race createRace(CreateRaceCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        UUID raceId = Optional.ofNullable(command.raceId()).orElse(UUID.randomUUID());
        if (raceRepository.existsByMeetingAndNumber(command.meetingId(), command.raceNumber())) {
            throw new RaceLifecycleException(
                    "Race %s number %d already exists".formatted(command.meetingId(), command.raceNumber()));
        }
        List<Pool> pools = command.pools().stream()
                .map(def -> Pool.draft(def.poolId(), def.poolCode()))
                .toList();

        Race race = Race.schedule(
                raceId,
                command.meetingId(),
                command.raceNumber(),
                command.scheduledStartTime(),
                command.meetingName(),
                command.venue(),
                pools,
                command.createdAt(),
                command.metadata()
        );

        raceRepository.save(race);
        dispatchEvents(race);
        return race;
    }

    public Race openRace(OpenRaceCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Race race = load(command.raceId());
        race.open(command.occurredAt(), command.metadata());
        raceRepository.save(race);
        dispatchEvents(race);
        return race;
    }

    public Race closeRace(CloseRaceCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Race race = load(command.raceId());
        race.close(command.occurredAt(), command.metadata());
        raceRepository.save(race);
        dispatchEvents(race);
        return race;
    }

    public Race publishResult(PublishRaceResultCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Race race = load(command.raceId());
        RaceResult result = new RaceResult(
                command.officialOutcome(),
                command.publishedAt(),
                command.sourceSystem(),
                command.remarks()
        );
        race.publishResult(result, command.metadata());
        raceRepository.save(race);
        dispatchEvents(race);
        return race;
    }

    public Race cancelRace(CancelRaceCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Race race = load(command.raceId());
        race.cancel(command.reason(), command.occurredAt(), command.metadata());
        raceRepository.save(race);
        dispatchEvents(race);
        return race;
    }

    public Race getRace(UUID raceId) {
        return load(Objects.requireNonNull(raceId, "raceId must not be null"));
    }

    private Race load(UUID raceId) {
        return raceRepository.findById(raceId)
                .orElseThrow(() -> new RaceNotFoundException(raceId));
    }

    private void dispatchEvents(Race race) {
        List<RaceDomainEvent> events = race.pullDomainEvents();
        if (!events.isEmpty()) {
            eventPublisher.publishAll(events);
        }
    }
}
