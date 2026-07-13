package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceCandidate;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceStatus;
import com.zero.settlement.domain.application.service.carryforward.RaceScheduleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(JpaRaceScheduleRepository.class)
class JpaRaceScheduleRepositoryTest {

    private static final Instant SOURCE_START = Instant.parse("2026-07-13T10:00:00Z");

    @Autowired
    private RaceScheduleRepository repository;

    @Autowired
    private CarryForwardRaceScheduleJpaRepository jpaRepository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @Test
    void findsNextEligibleRaceInSameMeeting() {
        save(race("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));

        List<CarryForwardRaceCandidate> candidates = repository.findCandidateRacesInMeeting(
                "meeting-perth", SOURCE_START, 1, "QUARTET");

        assertThat(candidates).extracting(CarryForwardRaceCandidate::raceId).containsExactly("race-2");
        assertThat(candidates.getFirst().availablePoolTypes()).containsExactly("QUARTET");
        assertThat(candidates.getFirst().raceStatus()).isEqualTo(CarryForwardRaceStatus.SCHEDULED);
    }

    @Test
    void excludesSourceRaceAndRacesBeforeSourceRace() {
        save(race("source-race", "meeting-perth", "PERTH", "AUSTRALIA", 1,
                "2026-07-13T10:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));
        save(race("before-source", "meeting-perth", "PERTH", "AUSTRALIA", 0,
                "2026-07-13T09:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));
        save(race("after-source", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T10:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));

        List<CarryForwardRaceCandidate> candidates = repository.findCandidateRacesInMeeting(
                "meeting-perth", SOURCE_START, 1, "QUARTET");

        assertThat(candidates).extracting(CarryForwardRaceCandidate::raceId)
                .containsExactly("after-source");
    }

    @Test
    void filtersWrongPoolTypeUnavailablePoolAndUnknownPoolCode() {
        save(race("wrong-pool", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", "SCHEDULED", List.of("TCE"), List.of()));
        save(race("unavailable-pool", "meeting-perth", "PERTH", "AUSTRALIA", 3,
                "2026-07-13T12:00:00Z", "SCHEDULED", List.of("QTT"), List.of("QTT")));
        save(race("unknown-pool", "meeting-perth", "PERTH", "AUSTRALIA", 4,
                "2026-07-13T13:00:00Z", "SCHEDULED", List.of("UNKNOWN"), List.of()));
        save(race("target", "meeting-perth", "PERTH", "AUSTRALIA", 5,
                "2026-07-13T14:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));

        List<CarryForwardRaceCandidate> candidates = repository.findCandidateRacesInMeeting(
                "meeting-perth", SOURCE_START, 1, "QUARTET");

        assertThat(candidates).extracting(CarryForwardRaceCandidate::raceId).containsExactly("target");
    }

    @Test
    void filtersUnavailableRaceStatusesAndAllowsFutureConfiguredPoolNotYetOpen() {
        save(race("cancelled", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", "CANCELLED", List.of("QTT"), List.of()));
        save(race("void", "meeting-perth", "PERTH", "AUSTRALIA", 3,
                "2026-07-13T12:00:00Z", "VOID", List.of("QTT"), List.of()));
        save(race("abandoned", "meeting-perth", "PERTH", "AUSTRALIA", 4,
                "2026-07-13T13:00:00Z", "ABANDONED", List.of("QTT"), List.of()));
        save(race("completed", "meeting-perth", "PERTH", "AUSTRALIA", 5,
                "2026-07-13T14:00:00Z", "COMPLETED", List.of("QTT"), List.of()));
        save(race("scheduled", "meeting-perth", "PERTH", "AUSTRALIA", 6,
                "2026-07-13T15:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));

        List<CarryForwardRaceCandidate> candidates = repository.findCandidateRacesInMeeting(
                "meeting-perth", SOURCE_START, 1, "QUARTET");

        assertThat(candidates).extracting(CarryForwardRaceCandidate::raceId)
                .containsExactly("scheduled");
        assertThat(candidates).extracting(CarryForwardRaceCandidate::raceStatus)
                .containsExactly(CarryForwardRaceStatus.SCHEDULED);
    }

    @Test
    void ordersDeterministicallyByTimeRaceNumberAndRaceId() {
        save(race("race-c", "meeting-perth", "PERTH", "AUSTRALIA", 3,
                "2026-07-13T11:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));
        save(race("race-b", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));
        save(race("race-a", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));

        List<CarryForwardRaceCandidate> candidates = repository.findCandidateRacesInMeeting(
                "meeting-perth", SOURCE_START, 1, "QUARTET");

        assertThat(candidates).extracting(CarryForwardRaceCandidate::raceId)
                .containsExactly("race-a", "race-b", "race-c");
    }

    @Test
    void sameZoneQuerySpansMultipleMeetingsAndSupportsAliases() {
        save(race("tierce", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", "SCHEDULED", List.of("TCE"), List.of()));
        save(race("trio", "meeting-melbourne", "MELBOURNE", "AUSTRALIA", 2,
                "2026-07-13T12:00:00Z", "SCHEDULED", List.of("TRO", "TRI"), List.of()));
        save(race("quartet", "meeting-australia", "AUSTRALIA", "AUSTRALIA", 2,
                "2026-07-13T13:00:00Z", "SCHEDULED", List.of("QTT"), List.of()));

        assertThat(repository.findCandidateRacesInZone("AUSTRALIA", SOURCE_START, "source", "TIERCE"))
                .extracting(CarryForwardRaceCandidate::raceId).containsExactly("tierce");
        assertThat(repository.findCandidateRacesInZone("AUSTRALIA", SOURCE_START, "source", "TRIO"))
                .extracting(CarryForwardRaceCandidate::raceId).containsExactly("trio");
        assertThat(repository.findCandidateRacesInZone("AUSTRALIA", SOURCE_START, "source", "QUARTET"))
                .extracting(CarryForwardRaceCandidate::raceId).containsExactly("quartet");
    }

    private void save(CarryForwardRaceScheduleEntity entity) {
        jpaRepository.save(entity);
    }

    private CarryForwardRaceScheduleEntity race(String raceId,
                                                String meetingId,
                                                String meetingCode,
                                                String zoneCode,
                                                int raceNumber,
                                                String scheduledStartTime,
                                                String raceStatus,
                                                List<String> offeredPoolCodes,
                                                List<String> unavailablePoolCodes) {
        return new CarryForwardRaceScheduleEntity(
                raceId,
                meetingId,
                meetingCode,
                zoneCode,
                raceNumber,
                Instant.parse(scheduledStartTime),
                raceStatus,
                offeredPoolCodes,
                unavailablePoolCodes,
                Instant.parse("2026-07-13T00:00:00Z"),
                null,
                Instant.parse("2026-07-13T00:00:00Z")
        );
    }
}
