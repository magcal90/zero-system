package com.zero.settlement.domain.application.service.carryforward;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class CarryForwardTargetResolver {

    private static final Comparator<CarryForwardRaceCandidate> TARGET_ORDER =
            Comparator.comparing(CarryForwardRaceCandidate::scheduledStartTime)
                    .thenComparingInt(CarryForwardRaceCandidate::raceNumber)
                    .thenComparing(CarryForwardRaceCandidate::raceId);

    private final RaceScheduleRepository raceScheduleRepository;
    private final MeetingZoneMapping meetingZoneMapping;
    private final CarryForwardTargetEligibilityPolicy eligibilityPolicy;
    private final Clock clock;

    public CarryForwardTargetResolver(RaceScheduleRepository raceScheduleRepository,
                                      MeetingZoneMapping meetingZoneMapping,
                                      CarryForwardTargetEligibilityPolicy eligibilityPolicy,
                                      Clock clock) {
        this.raceScheduleRepository = Objects.requireNonNull(raceScheduleRepository, "raceScheduleRepository");
        this.meetingZoneMapping = Objects.requireNonNull(meetingZoneMapping, "meetingZoneMapping");
        this.eligibilityPolicy = Objects.requireNonNull(eligibilityPolicy, "eligibilityPolicy");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public CarryForwardTargetResolver(RaceScheduleRepository raceScheduleRepository,
                                      MeetingZoneMapping meetingZoneMapping) {
        this(raceScheduleRepository, meetingZoneMapping, new CarryForwardTargetEligibilityPolicy(), Clock.systemUTC());
    }

    public CarryForwardTargetResolution resolve(CarryForwardTargetRequest request) {
        Objects.requireNonNull(request, "request");
        Optional<String> sourceZone = resolveSourceZone(request);
        if (sourceZone.isEmpty()) {
            return CarryForwardTargetResolution.unresolved(
                    request,
                    CarryForwardResolutionStatus.PENDING_EXTERNAL_ANNOUNCEMENT,
                    "source meeting is outside canonical meeting-to-zone mapping",
                    false
            );
        }

        Optional<CarryForwardRaceCandidate> sameMeetingTarget = nextEligible(raceScheduleRepository.findCandidateRacesInMeeting(
                request.sourceMeetingId(),
                request.sourceScheduledStartTime(),
                request.sourceRaceNumber(),
                request.poolType()
        ), request);
        if (sameMeetingTarget.isPresent()) {
            return CarryForwardTargetResolution.resolved(
                    request,
                    sameMeetingTarget.get(),
                    CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING,
                    clock.instant()
            );
        }

        Optional<CarryForwardRaceCandidate> sameZoneTarget = nextEligible(raceScheduleRepository.findCandidateRacesInZone(
                sourceZone.get(),
                request.sourceScheduledStartTime(),
                request.sourceRaceId(),
                request.poolType()
        ), request);
        if (sameZoneTarget.isPresent()) {
            return CarryForwardTargetResolution.resolved(
                    request,
                    sameZoneTarget.get(),
                    CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE,
                    clock.instant()
            );
        }

        return CarryForwardTargetResolution.unresolved(
                request,
                CarryForwardResolutionStatus.NO_TARGET_FOUND,
                "no eligible future race currently available",
                true
        );
    }

    private Optional<String> resolveSourceZone(CarryForwardTargetRequest request) {
        if (request.sourceZone() != null) {
            return Optional.of(request.sourceZone());
        }
        return meetingZoneMapping.findZoneForMeeting(request.sourceMeetingName(), request.sourceScheduledStartTime());
    }

    private Optional<CarryForwardRaceCandidate> nextEligible(List<CarryForwardRaceCandidate> candidates,
                                                            CarryForwardTargetRequest request) {
        return candidates.stream()
                .filter(candidate -> eligibilityPolicy.isEligible(request, candidate))
                .sorted(TARGET_ORDER)
                .findFirst();
    }
}
