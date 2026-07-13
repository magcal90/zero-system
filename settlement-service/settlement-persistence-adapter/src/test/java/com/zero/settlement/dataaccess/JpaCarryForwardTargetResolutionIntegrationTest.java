package com.zero.settlement.dataaccess;

import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardPostDeclarationOrchestrator;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardInstructionRepository;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardPoolAvailabilityUpdateCommand;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardResolutionStatus;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleProjectionUpdater;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleUpdateCommand;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceStatus;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardTargetEligibilityPolicy;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardTargetRequest;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardTargetResolver;
import com.zero.settlement.domain.application.service.carryforward.ResolveCarryForwardTargetUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.IncorrectResultSizeDataAccessException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import({
        JpaRaceScheduleRepository.class,
        JpaMeetingZoneMapping.class,
        JpaCarryForwardInstructionRepository.class,
        JpaPendingCarryForwardPoolEventRepository.class,
        CarryForwardRaceScheduleProjectionUpdater.class
})
class JpaCarryForwardTargetResolutionIntegrationTest {

    private static final Instant SOURCE_START = Instant.parse("2026-07-13T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-07-13T10:05:00Z"), ZoneOffset.UTC);

    @Autowired
    private JpaRaceScheduleRepository raceScheduleRepository;

    @Autowired
    private JpaMeetingZoneMapping meetingZoneMapping;

    @Autowired
    private CarryForwardInstructionRepository instructionRepository;

    @Autowired
    private CarryForwardRaceScheduleProjectionUpdater projectionUpdater;

    @Autowired
    private CarryForwardRaceScheduleJpaRepository scheduleJpaRepository;

    @Autowired
    private MeetingZoneMappingJpaRepository mappingJpaRepository;

    @Autowired
    private PendingCarryForwardPoolEventJpaRepository pendingPoolEventJpaRepository;

    private ResolveCarryForwardTargetUseCase useCase;
    private CarryForwardPostDeclarationOrchestrator orchestrator;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @BeforeEach
    void setUp() {
        CarryForwardTargetResolver resolver = new CarryForwardTargetResolver(
                raceScheduleRepository,
                meetingZoneMapping,
                new CarryForwardTargetEligibilityPolicy(),
                CLOCK
        );
        useCase = new ResolveCarryForwardTargetUseCase(instructionRepository, resolver, CLOCK);
        orchestrator = new CarryForwardPostDeclarationOrchestrator(raceScheduleRepository, useCase);
    }

    @Test
    void realAdaptersAllowSameMeetingResolution() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        race("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", "SCHEDULED", List.of("QTT"), List.of());

        var instruction = useCase.resolve(request("div-same-meeting", "PERTH"));

        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(instruction.targetRaceId()).contains("race-2");
    }

    @Test
    void realAdaptersAllowSameZoneFallback() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        race("zone-race", "meeting-melbourne", "MELBOURNE", "AUSTRALIA", 2,
                "2026-07-13T12:00:00Z", "SCHEDULED", List.of("QTT"), List.of());

        var instruction = useCase.resolve(request("div-same-zone", "PERTH"));

        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE);
        assertThat(instruction.targetRaceId()).contains("zone-race");
    }

    @Test
    void unmappedMeetingProducesPendingExternalAnnouncement() {
        var instruction = useCase.resolve(request("div-unmapped", "UNKNOWN"));

        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.PENDING_EXTERNAL_ANNOUNCEMENT);
        assertThat(instruction.retryable()).isFalse();
    }

    @Test
    void mappedMeetingWithNoEligibleRaceProducesRetryableNoTargetFound() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);

        var instruction = useCase.resolve(request("div-no-target", "PERTH"));

        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.NO_TARGET_FOUND);
        assertThat(instruction.retryable()).isTrue();
    }

    @Test
    void ambiguousReferenceDataFailureIsNotMisclassifiedAsBusinessStatus() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        map("perth-map-overlap", "PERTH", "OTHER", "2026-06-01T00:00:00Z", null);

        assertThatThrownBy(() -> useCase.resolve(request("div-infra", "PERTH")))
                .isInstanceOf(IncorrectResultSizeDataAccessException.class);
    }

    @Test
    void projectionUpdaterPopulatesRaceScheduleUsedBySameMeetingResolution() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        upsertProjectionRace("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");
        offerPool("race-2", "QUARTET", "2026-07-13T09:01:00Z");

        var instruction = useCase.resolve(request("div-projection-same-meeting", "PERTH"));

        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(instruction.targetRaceId()).contains("race-2");
    }

    @Test
    void postDeclarationOrchestratorPersistsInstructionFromCommittedCarryForwardEvent() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        upsertProjectionRace("source-race", "meeting-perth", "PERTH", "AUSTRALIA", 1,
                "2026-07-13T10:00:00Z", CarryForwardRaceStatus.COMPLETED, "2026-07-13T09:00:00Z");
        upsertProjectionRace("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");
        offerPool("race-2", "QUARTET", "2026-07-13T09:01:00Z");

        var instruction = orchestrator.process(new CarryForwardDividendDeclaredData(
                "div-post-declaration",
                "source-race",
                "QTT",
                new BigDecimal("1050.00"),
                Instant.parse("2026-07-13T10:05:00Z")
        ));

        assertThat(instruction).isPresent();
        assertThat(instruction.get().resolutionStatus())
                .isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(instructionRepository.findByBusinessKey("div-post-declaration:QUARTET"))
                .isPresent()
                .get()
                .extracting(saved -> saved.targetRaceId().orElseThrow())
                .isEqualTo("race-2");
    }

    @Test
    void earlyPoolEventSurvivesAndMergesWhenRaceCreatedArrives() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        offerPool("race-2", "QUARTET", "2026-07-13T09:05:00Z");

        assertThat(scheduleJpaRepository.findById("race-2")).isEmpty();
        assertThat(pendingPoolEventJpaRepository.findByRaceId("race-2")).hasSize(1);

        upsertProjectionRace("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");

        assertThat(pendingPoolEventJpaRepository.findByRaceId("race-2")).isEmpty();
        var instruction = useCase.resolve(request("div-out-of-order-merge", "PERTH"));
        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(instruction.targetRaceId()).contains("race-2");
    }

    @Test
    void earlyCancellationKeepsConvergedRacePoolUnavailable() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        offerPool("race-2", "QUARTET", "2026-07-13T09:00:00Z");
        projectionUpdater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                "race-2",
                "QUARTET",
                CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.UNAVAILABLE,
                Instant.parse("2026-07-13T09:05:00Z")
        ));
        upsertProjectionRace("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");

        var instruction = useCase.resolve(request("div-out-of-order-unavailable", "PERTH"));

        assertThat(instruction.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.NO_TARGET_FOUND);
        assertThat(instruction.targetRaceId()).isEmpty();
    }

    @Test
    void duplicateEarlyPoolEventsCreateOnePendingRecordAndOneProjectionRow() {
        offerPool("race-2", "QUARTET", "2026-07-13T09:05:00Z");
        offerPool("race-2", "QUARTET", "2026-07-13T09:05:00Z");

        assertThat(pendingPoolEventJpaRepository.findByRaceId("race-2")).hasSize(1);

        upsertProjectionRace("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");

        assertThat(scheduleJpaRepository.findAll())
                .extracting(CarryForwardRaceScheduleEntity::getRaceId)
                .containsExactly("race-2");
    }

    @Test
    void reschedulingProjectionChangesResolverOrdering() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        upsertProjectionRace("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");
        upsertProjectionRace("race-3", "meeting-perth", "PERTH", "AUSTRALIA", 3,
                "2026-07-13T12:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");
        offerPool("race-2", "QUARTET", "2026-07-13T09:01:00Z");
        offerPool("race-3", "QUARTET", "2026-07-13T09:01:00Z");
        upsertProjectionRace("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 4,
                "2026-07-13T13:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:10:00Z");

        var instruction = useCase.resolve(request("div-projection-reschedule", "PERTH"));

        assertThat(instruction.targetRaceId()).contains("race-3");
    }

    @Test
    void cancelledProjectionTargetIsNoLongerSelectedAndNewPoolConfigurationIsSelectable() {
        map("perth-map", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null);
        upsertProjectionRace("race-2", "meeting-perth", "PERTH", "AUSTRALIA", 2,
                "2026-07-13T11:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");
        upsertProjectionRace("race-3", "meeting-perth", "PERTH", "AUSTRALIA", 3,
                "2026-07-13T12:00:00Z", CarryForwardRaceStatus.SCHEDULED, "2026-07-13T09:00:00Z");
        offerPool("race-2", "QUARTET", "2026-07-13T09:01:00Z");
        projectionUpdater.updateRaceStatus("race-2", CarryForwardRaceStatus.CANCELLED,
                Instant.parse("2026-07-13T09:10:00Z"));
        offerPool("race-3", "QUARTET", "2026-07-13T09:11:00Z");

        var instruction = useCase.resolve(request("div-projection-cancelled", "PERTH"));

        assertThat(instruction.targetRaceId()).contains("race-3");
    }

    private CarryForwardTargetRequest request(String dividendId, String meetingCode) {
        return new CarryForwardTargetRequest(
                dividendId,
                "source-race",
                "meeting-perth",
                meetingCode,
                SOURCE_START,
                1,
                null,
                "QUARTET",
                new BigDecimal("1050.00")
        );
    }

    private void race(String raceId,
                      String meetingId,
                      String meetingCode,
                      String zoneCode,
                      int raceNumber,
                      String scheduledStartTime,
                      String raceStatus,
                      List<String> offeredPoolCodes,
                      List<String> unavailablePoolCodes) {
        scheduleJpaRepository.save(new CarryForwardRaceScheduleEntity(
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
        ));
    }

    private void map(String id, String meetingCode, String zoneCode, String effectiveFrom, String effectiveTo) {
        mappingJpaRepository.save(new MeetingZoneMappingEntity(
                id,
                meetingCode,
                zoneCode,
                Instant.parse(effectiveFrom),
                effectiveTo == null ? null : Instant.parse(effectiveTo),
                true,
                Instant.parse("2026-07-13T00:00:00Z"),
                Instant.parse("2026-07-13T00:00:00Z")
        ));
    }

    private void upsertProjectionRace(String raceId,
                                      String meetingId,
                                      String meetingCode,
                                      String zone,
                                      int raceNumber,
                                      String scheduledStartTime,
                                      CarryForwardRaceStatus status,
                                      String sourceUpdatedAt) {
        projectionUpdater.upsertRace(new CarryForwardRaceScheduleUpdateCommand(
                raceId,
                meetingId,
                meetingCode,
                zone,
                raceNumber,
                Instant.parse(scheduledStartTime),
                status,
                Instant.parse(sourceUpdatedAt)
        ));
    }

    private void offerPool(String raceId, String poolType, String sourceUpdatedAt) {
        projectionUpdater.updatePoolAvailability(new CarryForwardPoolAvailabilityUpdateCommand(
                raceId,
                poolType,
                CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED,
                Instant.parse(sourceUpdatedAt)
        ));
    }
}
