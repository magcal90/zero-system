package com.zero.settlement.domain.application.service.carryforward;

import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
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

class CarryForwardPostDeclarationOrchestratorTest {

    private static final Instant SOURCE_TIME = Instant.parse("2026-07-13T08:00:00Z");

    @Test
    void buildsTargetRequestFromRaceScheduleProjection() {
        FakeRaceScheduleProjectionRepository raceRepository = new FakeRaceScheduleProjectionRepository();
        raceRepository.save(sourceRace());
        RecordingResolveCarryForwardTargetUseCase resolver = new RecordingResolveCarryForwardTargetUseCase();
        CarryForwardPostDeclarationOrchestrator orchestrator =
                new CarryForwardPostDeclarationOrchestrator(raceRepository, resolver);

        Optional<CarryForwardInstruction> result = orchestrator.process(event("div-1", "TRO", new BigDecimal("1050.00")));

        assertThat(result).isPresent();
        CarryForwardTargetRequest request = resolver.requests.getFirst();
        assertThat(request.sourceDividendDeclarationId()).isEqualTo("div-1");
        assertThat(request.sourceRaceId()).isEqualTo("race-1");
        assertThat(request.sourceMeetingId()).isEqualTo("meeting-1");
        assertThat(request.sourceMeetingName()).isEqualTo("STC");
        assertThat(request.sourceScheduledStartTime()).isEqualTo(SOURCE_TIME);
        assertThat(request.sourceRaceNumber()).isEqualTo(3);
        assertThat(request.sourceZone()).isEqualTo("HK");
        assertThat(request.poolType()).isEqualTo("TRIO");
        assertThat(request.carryForwardAmount()).isEqualByComparingTo("1050.00");
    }

    @Test
    void ignoresDeferredJackpotProduct() {
        FakeRaceScheduleProjectionRepository raceRepository = new FakeRaceScheduleProjectionRepository();
        raceRepository.save(sourceRace());
        RecordingResolveCarryForwardTargetUseCase resolver = new RecordingResolveCarryForwardTargetUseCase();
        CarryForwardPostDeclarationOrchestrator orchestrator =
                new CarryForwardPostDeclarationOrchestrator(raceRepository, resolver);

        Optional<CarryForwardInstruction> result = orchestrator.process(event("div-1", "QDO", BigDecimal.TEN));

        assertThat(result).isEmpty();
        assertThat(resolver.requests).isEmpty();
    }

    @Test
    void failsForRetryWhenSourceRaceProjectionIsMissing() {
        CarryForwardPostDeclarationOrchestrator orchestrator =
                new CarryForwardPostDeclarationOrchestrator(
                        new FakeRaceScheduleProjectionRepository(),
                        new RecordingResolveCarryForwardTargetUseCase()
                );

        assertThatThrownBy(() -> orchestrator.process(event("div-1", "QTT", BigDecimal.TEN)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("race-1");
    }

    private CarryForwardDividendDeclaredData event(String declarationId, String poolType, BigDecimal amount) {
        return new CarryForwardDividendDeclaredData(declarationId, "race-1", poolType, amount, SOURCE_TIME);
    }

    private CarryForwardRaceScheduleProjection sourceRace() {
        return new CarryForwardRaceScheduleProjection(
                "race-1",
                "meeting-1",
                "STC",
                "HK",
                3,
                SOURCE_TIME,
                CarryForwardRaceStatus.SCHEDULED,
                Set.of("TRIO", "QUARTET"),
                Set.of(),
                SOURCE_TIME,
                SOURCE_TIME,
                SOURCE_TIME
        );
    }

    private static final class RecordingResolveCarryForwardTargetUseCase extends ResolveCarryForwardTargetUseCase {

        private final List<CarryForwardTargetRequest> requests = new ArrayList<>();

        private RecordingResolveCarryForwardTargetUseCase() {
            super(new NoopInstructionRepository(), new RecordingTargetResolver(), Clock.fixed(SOURCE_TIME, ZoneOffset.UTC));
        }

        @Override
        public CarryForwardInstruction resolve(CarryForwardTargetRequest request) {
            requests.add(request);
            return CarryForwardInstruction.create(
                    "instruction-1",
                    request,
                    noTargetFound(request),
                    SOURCE_TIME
            );
        }
    }

    private static final class RecordingTargetResolver extends CarryForwardTargetResolver {

        private RecordingTargetResolver() {
            super(new EmptyRaceScheduleRepository(), (meetingCode, effectiveAt) -> Optional.of("HK"));
        }

        @Override
        public CarryForwardTargetResolution resolve(CarryForwardTargetRequest request) {
            return noTargetFound(request);
        }
    }

    private static CarryForwardTargetResolution noTargetFound(CarryForwardTargetRequest request) {
        return CarryForwardTargetResolution.unresolved(
                request,
                CarryForwardResolutionStatus.NO_TARGET_FOUND,
                "test",
                true
        );
    }

    private static final class EmptyRaceScheduleRepository implements RaceScheduleRepository {

        @Override
        public List<CarryForwardRaceCandidate> findCandidateRacesInMeeting(String sourceMeetingId,
                                                                           java.time.Instant afterScheduledStartTime,
                                                                           int afterRaceSequence,
                                                                           String poolType) {
            return List.of();
        }

        @Override
        public List<CarryForwardRaceCandidate> findCandidateRacesInZone(String zone,
                                                                        java.time.Instant afterScheduledStartTime,
                                                                        String sourceRaceId,
                                                                        String poolType) {
            return List.of();
        }
    }

    private static final class FakeRaceScheduleProjectionRepository implements CarryForwardRaceScheduleProjectionRepository {

        private CarryForwardRaceScheduleProjection projection;

        @Override
        public Optional<CarryForwardRaceScheduleProjection> findByRaceId(String raceId) {
            return projection != null && projection.raceId().equals(raceId) ? Optional.of(projection) : Optional.empty();
        }

        @Override
        public void save(CarryForwardRaceScheduleProjection projection) {
            this.projection = projection;
        }
    }

    private static final class NoopInstructionRepository implements CarryForwardInstructionRepository {

        @Override
        public Optional<CarryForwardInstruction> findByBusinessKey(String businessKey) {
            return Optional.empty();
        }

        @Override
        public CarryForwardInstruction saveNew(CarryForwardInstruction instruction) {
            return instruction;
        }

        @Override
        public CarryForwardInstruction updateResolution(CarryForwardInstruction instruction) {
            return instruction;
        }

        @Override
        public List<CarryForwardInstruction> findRetryableUnresolved() {
            return List.of();
        }

        @Override
        public List<CarryForwardInstruction> findBySourceDividendDeclarationId(String sourceDividendDeclarationId) {
            return List.of();
        }
    }
}
