package com.zero.settlement.domain.application.service.carryforward;

import org.junit.jupiter.api.BeforeEach;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResolveCarryForwardTargetUseCaseTest {

    private static final Instant SOURCE_START = Instant.parse("2026-07-13T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-07-13T10:05:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private FakeCarryForwardInstructionRepository instructionRepository;
    private FakeRaceScheduleRepository scheduleRepository;
    private FakeMeetingZoneMapping zoneMapping;
    private ResolveCarryForwardTargetUseCase useCase;

    @BeforeEach
    void setUp() {
        instructionRepository = new FakeCarryForwardInstructionRepository();
        scheduleRepository = new FakeRaceScheduleRepository();
        zoneMapping = new FakeMeetingZoneMapping();
        CarryForwardTargetResolver resolver = new CarryForwardTargetResolver(
                scheduleRepository,
                zoneMapping,
                new CarryForwardTargetEligibilityPolicy(),
                CLOCK
        );
        useCase = new ResolveCarryForwardTargetUseCase(instructionRepository, resolver, CLOCK);
    }

    @Test
    void createsAndPersistsSameMeetingResolution() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardInstruction instruction = useCase.resolve(request());

        assertThat(instructionRepository.instructions).hasSize(1);
        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(instruction.targetRaceId()).contains("race-2");
        assertThat(instruction.targetPoolType()).isEqualTo("QUARTET");
        assertThat(instruction.createdAt()).isEqualTo(NOW);
        assertThat(instruction.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void createsAndPersistsSameZoneResolution() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("zone-race", "meeting-melbourne", "MELBOURNE", "AUSTRALIA", 1,
                "2026-07-13T12:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardInstruction instruction = useCase.resolve(request());

        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE);
        assertThat(instruction.targetRaceId()).contains("zone-race");
        assertThat(instruction.targetMeetingId()).contains("meeting-melbourne");
        assertThat(instruction.targetZone()).contains("AUSTRALIA");
    }

    @Test
    void persistsNoTargetFoundWithRetryableTrue() {
        zoneMapping.map("PERTH", "AUSTRALIA");

        CarryForwardInstruction instruction = useCase.resolve(request());

        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.NO_TARGET_FOUND);
        assertThat(instruction.retryable()).isTrue();
        assertThat(instruction.targetRaceId()).isEmpty();
        assertThat(instruction.resolutionReason()).contains("no eligible future race currently available");
    }

    @Test
    void retriesNoTargetFoundAndUpdatesExistingInstruction() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        CarryForwardInstruction first = useCase.resolve(request());
        scheduleRepository.add(candidate("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardInstruction second = useCase.resolve(request());

        assertThat(instructionRepository.instructions).hasSize(1);
        assertThat(second.instructionId()).isEqualTo(first.instructionId());
        assertThat(second.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(second.targetRaceId()).contains("race-2");
        assertThat(second.createdAt()).isEqualTo(first.createdAt());
        assertThat(second.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void doesNotCreateDuplicateInstructionOnRepeatedCalls() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardInstruction first = useCase.resolve(request());
        CarryForwardInstruction second = useCase.resolve(request());

        assertThat(instructionRepository.instructions).hasSize(1);
        assertThat(second).isEqualTo(first);
        assertThat(second.businessKey()).isEqualTo("div-1:QUARTET");
    }

    @Test
    void returnsExistingTerminalResolutionUnchanged() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));
        CarryForwardInstruction first = useCase.resolve(request());
        scheduleRepository.add(candidate("race-3", "meeting-perth", "PERTH", "AUSTRALIA", 3,
                "2026-07-13T12:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardInstruction second = useCase.resolve(request());

        assertThat(second).isEqualTo(first);
        assertThat(second.targetRaceId()).contains("race-2");
    }

    @Test
    void doesNotAutomaticallyOverwritePendingExternalAnnouncement() {
        CarryForwardInstruction first = useCase.resolve(request());
        zoneMapping.map("PERTH", "AUSTRALIA");
        scheduleRepository.add(candidate("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardInstruction second = useCase.resolve(request());

        assertThat(second).isEqualTo(first);
        assertThat(second.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.PENDING_EXTERNAL_ANNOUNCEMENT);
        assertThat(second.targetRaceId()).isEmpty();
    }

    @Test
    void rejectsZeroOrNegativeCarryForwardAmount() {
        assertThatThrownBy(() -> useCase.resolve(request(BigDecimal.ZERO)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("carryForwardAmount must be > 0");
        assertThatThrownBy(() -> useCase.resolve(request(new BigDecimal("-0.01"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("carryForwardAmount must be > 0");
    }

    @Test
    void preservesSourceAmountAndPoolTypeAcrossRetries() {
        zoneMapping.map("PERTH", "AUSTRALIA");
        CarryForwardInstruction first = useCase.resolve(request(new BigDecimal("1050.00")));
        scheduleRepository.add(candidate("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "QUARTET"));

        CarryForwardInstruction second = useCase.resolve(request(new BigDecimal("9999.00")));

        assertThat(second.instructionId()).isEqualTo(first.instructionId());
        assertThat(second.carryForwardAmount()).isEqualByComparingTo("1050.00");
        assertThat(second.poolType()).isEqualTo("QUARTET");
    }

    private CarryForwardTargetRequest request() {
        return request(new BigDecimal("1050.00"));
    }

    private CarryForwardTargetRequest request(BigDecimal amount) {
        return new CarryForwardTargetRequest(
                "div-1",
                "source-race",
                "meeting-perth",
                "PERTH",
                SOURCE_START,
                1,
                null,
                "QUARTET",
                amount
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

    private static final class FakeCarryForwardInstructionRepository implements CarryForwardInstructionRepository {
        private final List<CarryForwardInstruction> instructions = new ArrayList<>();

        @Override
        public Optional<CarryForwardInstruction> findByBusinessKey(String businessKey) {
            return instructions.stream()
                    .filter(instruction -> businessKey.equals(instruction.businessKey()))
                    .findFirst();
        }

        @Override
        public CarryForwardInstruction saveNew(CarryForwardInstruction instruction) {
            if (findByBusinessKey(instruction.businessKey()).isPresent()) {
                throw new IllegalStateException("duplicate business key");
            }
            instructions.add(instruction);
            return instruction;
        }

        @Override
        public CarryForwardInstruction updateResolution(CarryForwardInstruction instruction) {
            for (int i = 0; i < instructions.size(); i++) {
                if (instructions.get(i).instructionId().equals(instruction.instructionId())) {
                    instructions.set(i, instruction);
                    return instruction;
                }
            }
            throw new IllegalStateException("instruction not found");
        }

        @Override
        public List<CarryForwardInstruction> findRetryableUnresolved() {
            return instructions.stream()
                    .filter(CarryForwardInstruction::retryable)
                    .filter(instruction -> !instruction.isTerminalResolved())
                    .toList();
        }

        @Override
        public List<CarryForwardInstruction> findBySourceDividendDeclarationId(String sourceDividendDeclarationId) {
            return instructions.stream()
                    .filter(instruction -> sourceDividendDeclarationId.equals(instruction.sourceDividendDeclarationId()))
                    .toList();
        }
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
