package com.zero.settlement.domain.application.service.carryforward;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CarryForwardRaceScheduleProjectionUpdaterTest {

    private static final Instant CREATED_AT = Instant.parse("2026-07-13T10:00:00Z");
    private static final Instant LATER = Instant.parse("2026-07-13T10:05:00Z");

    private InMemoryRepository repository;
    private InMemoryPendingRepository pendingRepository;
    private CarryForwardRaceScheduleProjectionUpdater updater;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRepository();
        pendingRepository = new InMemoryPendingRepository();
        updater = new CarryForwardRaceScheduleProjectionUpdater(repository, pendingRepository);
    }

    @Test
    void raceCreatedInsertsProjectionAndDuplicateDoesNotCreateAnotherRow() {
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));

        assertThat(repository.rows).hasSize(1);
        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.meetingCode()).isEqualTo("PERTH");
        assertThat(projection.raceNumber()).isEqualTo(1);
        assertThat(projection.scheduledStartTime()).isEqualTo(Instant.parse("2026-07-13T11:00:00Z"));
        assertThat(projection.raceStatus()).isEqualTo(CarryForwardRaceStatus.SCHEDULED);
    }

    @Test
    void raceRescheduledUpdatesExistingProjection() {
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));
        updater.upsertRace(raceCommand(LATER, "2026-07-13T12:00:00Z", CarryForwardRaceStatus.SCHEDULED));

        assertThat(repository.rows.get("race-1").scheduledStartTime())
                .isEqualTo(Instant.parse("2026-07-13T12:00:00Z"));
    }

    @Test
    void staleRaceEventDoesNotOverwriteNewerData() {
        updater.upsertRace(raceCommand(LATER, "2026-07-13T12:00:00Z", CarryForwardRaceStatus.OPEN));
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));

        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.scheduledStartTime()).isEqualTo(Instant.parse("2026-07-13T12:00:00Z"));
        assertThat(projection.raceStatus()).isEqualTo(CarryForwardRaceStatus.OPEN);
    }

    @Test
    void raceStatusTransitionUpdatesProjectionAndStaleStatusIsIgnored() {
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));
        updater.updateRaceStatus("race-1", CarryForwardRaceStatus.CANCELLED, LATER);
        updater.updateRaceStatus("race-1", CarryForwardRaceStatus.OPEN, CREATED_AT);

        assertThat(repository.rows.get("race-1").raceStatus()).isEqualTo(CarryForwardRaceStatus.CANCELLED);
    }

    @Test
    void poolConfiguredAddsAvailabilityAndUnavailableRemovesEligibility() {
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED, LATER));
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.UNAVAILABLE, LATER.plusSeconds(1)));

        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.offeredPoolTypes()).containsExactly("QUARTET");
        assertThat(projection.unavailablePoolTypes()).containsExactly("QUARTET");
    }

    @Test
    void poolEventBeforeRaceEventIsStoredPendingUntilRaceCreated() {
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED, LATER));

        assertThat(repository.rows).isEmpty();
        assertThat(pendingRepository.rows).hasSize(1);
    }

    @Test
    void earlyPoolActivationIsAppliedWhenRaceCreatedArrivesLater() {
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED, LATER));
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));

        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.offeredPoolTypes()).containsExactly("QUARTET");
        assertThat(projection.unavailablePoolTypes()).isEmpty();
        assertThat(pendingRepository.rows).isEmpty();
    }

    @Test
    void earlyPoolCancellationIsAppliedWhenRaceCreatedArrivesLater() {
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.UNAVAILABLE, LATER));
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));

        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.offeredPoolTypes()).isEmpty();
        assertThat(projection.unavailablePoolTypes()).containsExactly("QUARTET");
    }

    @Test
    void newerEarlyPoolEventWinsBeforeRaceCreated() {
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED, CREATED_AT));
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.UNAVAILABLE, LATER));
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));

        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.offeredPoolTypes()).isEmpty();
        assertThat(projection.unavailablePoolTypes()).containsExactly("QUARTET");
    }

    @Test
    void newerEarlyReactivationWinsBeforeRaceCreated() {
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.UNAVAILABLE, CREATED_AT));
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED, LATER));
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));

        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.offeredPoolTypes()).containsExactly("QUARTET");
        assertThat(projection.unavailablePoolTypes()).isEmpty();
    }

    @Test
    void earlyPoolEventDoesNotCauseRaceCreatedToBeRejectedAsStale() {
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "QUARTET", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED, LATER));
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));

        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.meetingCode()).isEqualTo("PERTH");
        assertThat(projection.raceFactsUpdatedAt()).isEqualTo(CREATED_AT);
        assertThat(projection.poolFactsUpdatedAt()).isEqualTo(LATER);
    }

    @Test
    void poolNeedNotBeOpenToRemainEligibleWhenConfigured() {
        updater.upsertRace(raceCommand(CREATED_AT, "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED));
        updater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-1", "TIERCE", CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED, LATER));

        CarryForwardRaceScheduleProjection projection = repository.rows.get("race-1");
        assertThat(projection.raceStatus()).isEqualTo(CarryForwardRaceStatus.SCHEDULED);
        assertThat(projection.offeredPoolTypes()).containsExactly("TIERCE");
    }

    private CarryForwardRaceScheduleUpdateCommand raceCommand(Instant sourceUpdatedAt,
                                                             String scheduledStartTime,
                                                             CarryForwardRaceStatus raceStatus) {
        return new CarryForwardRaceScheduleUpdateCommand(
                "race-1",
                "meeting-1",
                "PERTH",
                "AUSTRALIA",
                1,
                Instant.parse(scheduledStartTime),
                raceStatus,
                sourceUpdatedAt
        );
    }

    private static final class InMemoryRepository implements CarryForwardRaceScheduleProjectionRepository {

        private final Map<String, CarryForwardRaceScheduleProjection> rows = new LinkedHashMap<>();

        @Override
        public Optional<CarryForwardRaceScheduleProjection> findByRaceId(String raceId) {
            return Optional.ofNullable(rows.get(raceId));
        }

        @Override
        public void save(CarryForwardRaceScheduleProjection projection) {
            rows.put(projection.raceId(), projection);
        }
    }

    private static final class InMemoryPendingRepository implements PendingCarryForwardPoolEventRepository {

        private final Map<String, PendingCarryForwardPoolEvent> rows = new LinkedHashMap<>();

        @Override
        public Optional<PendingCarryForwardPoolEvent> findByRaceIdAndPoolType(String raceId, String poolType) {
            return Optional.ofNullable(rows.get(raceId + ":" + poolType));
        }

        @Override
        public java.util.List<PendingCarryForwardPoolEvent> findByRaceId(String raceId) {
            return rows.values().stream()
                    .filter(row -> row.raceId().equals(raceId))
                    .toList();
        }

        @Override
        public void save(PendingCarryForwardPoolEvent event) {
            rows.put(event.raceId() + ":" + event.poolType(), event);
        }

        @Override
        public void deleteByRaceIdAndPoolType(String raceId, String poolType) {
            rows.remove(raceId + ":" + poolType);
        }
    }
}
