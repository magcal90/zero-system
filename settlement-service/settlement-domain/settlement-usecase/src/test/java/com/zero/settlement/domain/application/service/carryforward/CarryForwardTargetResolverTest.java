package com.zero.settlement.domain.application.service.carryforward;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CarryForwardTargetResolverTest {

    private static final Instant SOURCE_START = Instant.parse("2026-07-13T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-07-13T10:05:00Z"), ZoneOffset.UTC);

    private final FakeRaceScheduleRepository scheduleRepository = new FakeRaceScheduleRepository();
    private final FakeMeetingZoneMapping zoneMapping = new FakeMeetingZoneMapping();
    private final CarryForwardTargetResolver resolver = new CarryForwardTargetResolver(
            scheduleRepository,
            zoneMapping,
            new CarryForwardTargetEligibilityPolicy(),
            CLOCK
    );

    @Test
    void resolvesNextRaceInSameMeeting() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardTargetResolution resolution = resolver.resolve(request());

        assertThat(resolution.status()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(resolution.targetRaceId()).contains("race-2");
        assertThat(resolution.targetPoolType()).isEqualTo("QUARTET");
        assertThat(resolution.retryable()).isFalse();
        assertThat(resolution.resolvedAt()).contains(CLOCK.instant());
    }

    @Test
    void sameMeetingTakesPrecedenceOverSameZoneCandidate() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("zone-earlier", "meeting-melbourne", "MELBOURNE", "AUSTRALIA", 1,
                "2026-07-13T10:30:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));
        scheduleRepository.add(candidate("meeting-later", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:30:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardTargetResolution resolution = resolver.resolve(request());

        assertThat(resolution.status()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(resolution.targetRaceId()).contains("meeting-later");
    }

    @Test
    void fallsBackToNextRaceInSameZone() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("zone-target", "meeting-melbourne", "MELBOURNE", "AUSTRALIA", 2,
                "2026-07-13T12:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardTargetResolution resolution = resolver.resolve(request());

        assertThat(resolution.status()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE);
        assertThat(resolution.targetRaceId()).contains("zone-target");
        assertThat(resolution.targetMeetingId()).contains("meeting-melbourne");
        assertThat(resolution.targetZone()).contains("AUSTRALIA");
    }

    @Test
    void ignoresSameMeetingRaceThatDoesNotOfferSamePoolType() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("wrong-pool", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "TRIO"));
        scheduleRepository.add(candidate("zone-target", "meeting-melbourne", "MELBOURNE", "AUSTRALIA", 2,
                "2026-07-13T12:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardTargetResolution resolution = resolver.resolve(request());

        assertThat(resolution.status()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE);
        assertThat(resolution.targetRaceId()).contains("zone-target");
    }

    @Test
    void ignoresCancelledVoidAbandonedUnavailableAndCompletedRaces() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("cancelled", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.CANCELLED, "QUARTET"));
        scheduleRepository.add(candidate("void", "meeting-perth", "PERTH", "AUSTRALIA", 3,
                "2026-07-13T12:00:00Z", CarryForwardRaceStatus.VOID, "QUARTET"));
        scheduleRepository.add(candidate("abandoned", "meeting-perth", "PERTH", "AUSTRALIA", 4,
                "2026-07-13T13:00:00Z", CarryForwardRaceStatus.ABANDONED, "QUARTET"));
        scheduleRepository.add(candidate("unavailable", "meeting-perth", "PERTH", "AUSTRALIA", 5,
                "2026-07-13T14:00:00Z", CarryForwardRaceStatus.UNAVAILABLE, "QUARTET"));
        scheduleRepository.add(candidate("completed", "meeting-perth", "PERTH", "AUSTRALIA", 6,
                "2026-07-13T15:00:00Z", CarryForwardRaceStatus.COMPLETED, "QUARTET"));
        scheduleRepository.add(candidate("eligible", "meeting-perth", "PERTH", "AUSTRALIA", 7,
                "2026-07-13T16:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardTargetResolution resolution = resolver.resolve(request());

        assertThat(resolution.status()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(resolution.targetRaceId()).contains("eligible");
    }

    @Test
    void doesNotSelectSourceRaceOrRaceBeforeSourceRace() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("source-race", "meeting-perth", "PERTH", "AUSTRALIA", 1,
                "2026-07-13T10:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));
        scheduleRepository.add(candidate("before-source", "meeting-perth", "PERTH", "AUSTRALIA", 0,
                "2026-07-13T09:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));
        scheduleRepository.add(candidate("after-source", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T10:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardTargetResolution resolution = resolver.resolve(request());

        assertThat(resolution.targetRaceId()).contains("after-source");
    }

    @Test
    void returnsPendingExternalAnnouncementForUnmappedMeeting() {
        CarryForwardTargetResolution resolution = resolver.resolve(request());

        assertThat(resolution.status()).isEqualTo(CarryForwardResolutionStatus.PENDING_EXTERNAL_ANNOUNCEMENT);
        assertThat(resolution.targetRaceId()).isEmpty();
        assertThat(resolution.retryable()).isFalse();
        assertThat(resolution.reason()).contains("source meeting is outside canonical meeting-to-zone mapping");
    }

    @Test
    void returnsRetryableNoTargetWhenMappedButNoEligibleFutureRaceExists() {
        zoneMapping.map("PERTH", "AUSTRALIA");

        CarryForwardTargetResolution resolution = resolver.resolve(request());

        assertThat(resolution.status()).isEqualTo(CarryForwardResolutionStatus.NO_TARGET_FOUND);
        assertThat(resolution.targetRaceId()).isEmpty();
        assertThat(resolution.retryable()).isTrue();
        assertThat(resolution.reason()).contains("no eligible future race currently available");
    }

    @Test
    void preservesSuppliedAuthoritativeZone() {
        scheduleRepository.add(candidate("zone-target", "meeting-melbourne", "MELBOURNE", "AUSTRALIA", 2,
                "2026-07-13T12:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardTargetResolution resolution = resolver.resolve(new CarryForwardTargetRequest(
                "div-1",
                "source-race",
                "meeting-perth",
                "PERTH",
                SOURCE_START,
                1,
                "AUSTRALIA",
                "QUARTET",
                new BigDecimal("1050.00")
        ));

        assertThat(resolution.status()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE);
        assertThat(resolution.targetRaceId()).contains("zone-target");
    }

    @Test
    void repeatedCallsProduceSameDeterministicResolution() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("race-b", "meeting-perth", "PERTH", "AUSTRALIA", 3,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));
        scheduleRepository.add(candidate("race-a", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardTargetResolution first = resolver.resolve(request());
        CarryForwardTargetResolution second = resolver.resolve(request());

        assertThat(first).isEqualTo(second);
        assertThat(first.targetRaceId()).contains("race-a");
        assertThat(first.businessKey()).isEqualTo("div-1:QUARTET");
    }

    private CarryForwardTargetRequest request() {
        return new CarryForwardTargetRequest(
                "div-1",
                "source-race",
                "meeting-perth",
                "PERTH",
                SOURCE_START,
                1,
                null,
                "QUARTET",
                new BigDecimal("1050.00")
        );
    }

    private CarryForwardRaceCandidate candidate(String raceId,
                                                String meetingId,
                                                String meetingName,
                                                String zone,
                                                int raceNumber,
                                                String scheduledStartTime,
                                                CarryForwardRaceStatus status,
                                                String... poolTypes) {
        return new CarryForwardRaceCandidate(
                raceId,
                meetingId,
                meetingName,
                zone,
                raceNumber,
                Instant.parse(scheduledStartTime),
                status,
                Set.of(poolTypes)
        );
    }

    private static final class FakeRaceScheduleRepository implements RaceScheduleRepository {
        private final List<CarryForwardRaceCandidate> candidates = new ArrayList<>();

        void add(CarryForwardRaceCandidate candidate) {
            candidates.add(candidate);
        }

        @Override
        public List<CarryForwardRaceCandidate> findCandidateRacesInMeeting(String sourceMeetingId,
                                                                           Instant afterScheduledStartTime,
                                                                           int afterRaceSequence,
                                                                           String poolType) {
            return candidates.stream()
                    .filter(candidate -> sourceMeetingId.equals(candidate.meetingId()))
                    .toList();
        }

        @Override
        public List<CarryForwardRaceCandidate> findCandidateRacesInZone(String zone,
                                                                        Instant afterScheduledStartTime,
                                                                        String sourceRaceId,
                                                                        String poolType) {
            return candidates.stream()
                    .filter(candidate -> zone.equals(candidate.zone()))
                    .toList();
        }
    }

    private static final class FakeMeetingZoneMapping implements MeetingZoneMapping {
        private final java.util.Map<String, String> zones = new java.util.HashMap<>();

        void map(String meetingName, String zone) {
            zones.put(meetingName, zone);
        }

        @Override
        public Optional<String> findZoneForMeeting(String meetingCode, Instant effectiveAt) {
            return Optional.ofNullable(zones.get(meetingCode));
        }
    }
}
