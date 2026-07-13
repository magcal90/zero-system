package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.CarryForwardInstruction;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardInstructionRepository;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardResolutionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(JpaCarryForwardInstructionRepository.class)
class JpaCarryForwardInstructionRepositoryTest {

    private static final Instant SOURCE_START = Instant.parse("2026-07-13T10:00:00Z");
    private static final Instant CREATED_AT = Instant.parse("2026-07-13T10:05:00Z");
    private static final Instant RESOLVED_AT = Instant.parse("2026-07-13T10:06:00Z");

    @Autowired
    private CarryForwardInstructionRepository repository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @Test
    void roundTripsResolvedSameMeetingInstruction() {
        CarryForwardInstruction saved = repository.saveNew(resolved(
                "instruction-1",
                "div-1:QUARTET",
                CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING,
                "race-2",
                "meeting-perth",
                "AUSTRALIA"
        ));

        CarryForwardInstruction loaded = repository.findByBusinessKey("div-1:QUARTET").orElseThrow();

        assertThat(loaded.instructionId()).isEqualTo(saved.instructionId());
        assertThat(loaded.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(loaded.targetRaceId()).contains("race-2");
        assertThat(loaded.targetMeetingId()).contains("meeting-perth");
        assertThat(loaded.targetZone()).contains("AUSTRALIA");
        assertThat(loaded.targetPoolType()).isEqualTo("QUARTET");
        assertThat(loaded.carryForwardAmount()).isEqualByComparingTo("1050.00");
        assertThat(loaded.version()).isNotNull();
    }

    @Test
    void roundTripsResolvedSameZoneInstruction() {
        repository.saveNew(resolved(
                "instruction-2",
                "div-2:QUARTET",
                CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE,
                "race-zone",
                "meeting-melbourne",
                "AUSTRALIA"
        ));

        CarryForwardInstruction loaded = repository.findByBusinessKey("div-2:QUARTET").orElseThrow();

        assertThat(loaded.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE);
        assertThat(loaded.targetRaceId()).contains("race-zone");
        assertThat(loaded.targetMeetingId()).contains("meeting-melbourne");
    }

    @Test
    void roundTripsUnresolvedRetryableInstructionWithNullTargetFields() {
        repository.saveNew(unresolved(
                "instruction-3",
                "div-3:QUARTET",
                CarryForwardResolutionStatus.NO_TARGET_FOUND,
                "no eligible future race currently available",
                true
        ));

        CarryForwardInstruction loaded = repository.findByBusinessKey("div-3:QUARTET").orElseThrow();

        assertThat(loaded.targetRaceId()).isEmpty();
        assertThat(loaded.targetMeetingId()).isEmpty();
        assertThat(loaded.targetZone()).isEmpty();
        assertThat(loaded.resolvedAt()).isEmpty();
        assertThat(loaded.retryable()).isTrue();
        assertThat(loaded.resolutionReason()).contains("no eligible future race currently available");
        assertThat(repository.findRetryableUnresolved()).extracting(CarryForwardInstruction::instructionId)
                .containsExactly("instruction-3");
    }

    @Test
    void roundTripsPendingExternalAnnouncementInstruction() {
        repository.saveNew(unresolved(
                "instruction-4",
                "div-4:QUARTET",
                CarryForwardResolutionStatus.PENDING_EXTERNAL_ANNOUNCEMENT,
                "source meeting is outside canonical meeting-to-zone mapping",
                false
        ));

        CarryForwardInstruction loaded = repository.findByBusinessKey("div-4:QUARTET").orElseThrow();

        assertThat(loaded.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.PENDING_EXTERNAL_ANNOUNCEMENT);
        assertThat(loaded.retryable()).isFalse();
        assertThat(repository.findRetryableUnresolved()).isEmpty();
    }

    @Test
    void updatesResolutionWithoutChangingSourceFacts() {
        CarryForwardInstruction original = repository.saveNew(unresolved(
                "instruction-5",
                "div-5:QUARTET",
                CarryForwardResolutionStatus.NO_TARGET_FOUND,
                "no eligible future race currently available",
                true
        ));
        CarryForwardInstruction updated = original.withResolution(
                new com.zero.settlement.domain.application.service.carryforward.CarryForwardTargetResolution(
                        original.sourceDividendDeclarationId(),
                        Optional.of("race-2"),
                        Optional.of("meeting-perth"),
                        Optional.of("PERTH"),
                        Optional.of("AUSTRALIA"),
                        "QUARTET",
                        CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING,
                        Optional.empty(),
                        Optional.of(RESOLVED_AT),
                        false
                ),
                Instant.parse("2026-07-13T10:07:00Z")
        );

        CarryForwardInstruction saved = repository.updateResolution(updated);

        assertThat(saved.instructionId()).isEqualTo(original.instructionId());
        assertThat(saved.sourceDividendDeclarationId()).isEqualTo(original.sourceDividendDeclarationId());
        assertThat(saved.sourceRaceId()).isEqualTo(original.sourceRaceId());
        assertThat(saved.poolType()).isEqualTo(original.poolType());
        assertThat(saved.carryForwardAmount()).isEqualByComparingTo(original.carryForwardAmount());
        assertThat(saved.resolutionStatus()).isEqualTo(CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING);
        assertThat(saved.targetRaceId()).contains("race-2");
    }

    @Test
    void findsInstructionsBySourceDividendDeclarationIdInCreationOrder() {
        repository.saveNew(unresolved("instruction-b", "div-shared:TRIO",
                CarryForwardResolutionStatus.NO_TARGET_FOUND, "no target", true,
                Instant.parse("2026-07-13T10:06:00Z")));
        repository.saveNew(unresolved("instruction-a", "div-shared:QUARTET",
                CarryForwardResolutionStatus.NO_TARGET_FOUND, "no target", true,
                Instant.parse("2026-07-13T10:05:00Z")));

        List<CarryForwardInstruction> instructions = repository.findBySourceDividendDeclarationId("div-shared");

        assertThat(instructions).extracting(CarryForwardInstruction::instructionId)
                .containsExactly("instruction-a", "instruction-b");
    }

    @Test
    void findsInstructionsBySourceDividendDeclarationIdsForListQueries() {
        repository.saveNew(unresolved("instruction-7", "div-7:TRIO",
                CarryForwardResolutionStatus.NO_TARGET_FOUND, "no target", true));
        repository.saveNew(resolved(
                "instruction-8",
                "div-8:QUARTET",
                CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE,
                "race-zone",
                "meeting-zone",
                "AUSTRALIA"
        ));

        List<CarryForwardInstruction> instructions =
                repository.findBySourceDividendDeclarationIds(List.of("div-7", "div-8", "missing"));

        assertThat(instructions).extracting(CarryForwardInstruction::sourceDividendDeclarationId)
                .containsExactly("div-7", "div-8");
        assertThat(instructions).extracting(CarryForwardInstruction::carryForwardAmount)
                .allSatisfy(amount -> assertThat(amount).isEqualByComparingTo("1050.00"));
    }

    @Test
    void enforcesUniqueSourceDividendAndPoolTypeBusinessKey() {
        repository.saveNew(unresolved(
                "instruction-6",
                "div-6:QUARTET",
                CarryForwardResolutionStatus.NO_TARGET_FOUND,
                "no target",
                true
        ));

        assertThatThrownBy(() -> repository.saveNew(unresolved(
                "instruction-duplicate",
                "div-6:QUARTET",
                CarryForwardResolutionStatus.NO_TARGET_FOUND,
                "no target",
                true
        ))).isInstanceOf(DataIntegrityViolationException.class);
    }

    private CarryForwardInstruction resolved(String instructionId,
                                             String businessKey,
                                             CarryForwardResolutionStatus status,
                                             String targetRaceId,
                                             String targetMeetingId,
                                             String targetZone) {
        return base(
                instructionId,
                businessKey,
                Optional.of(targetRaceId),
                Optional.of(targetMeetingId),
                Optional.of(targetZone),
                status,
                Optional.empty(),
                false,
                Optional.of(RESOLVED_AT),
                CREATED_AT
        );
    }

    private CarryForwardInstruction unresolved(String instructionId,
                                               String businessKey,
                                               CarryForwardResolutionStatus status,
                                               String reason,
                                               boolean retryable) {
        return unresolved(instructionId, businessKey, status, reason, retryable, CREATED_AT);
    }

    private CarryForwardInstruction unresolved(String instructionId,
                                               String businessKey,
                                               CarryForwardResolutionStatus status,
                                               String reason,
                                               boolean retryable,
                                               Instant createdAt) {
        return base(
                instructionId,
                businessKey,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                status,
                Optional.of(reason),
                retryable,
                Optional.empty(),
                createdAt
        );
    }

    private CarryForwardInstruction base(String instructionId,
                                         String businessKey,
                                         Optional<String> targetRaceId,
                                         Optional<String> targetMeetingId,
                                         Optional<String> targetZone,
                                         CarryForwardResolutionStatus status,
                                         Optional<String> reason,
                                         boolean retryable,
                                         Optional<Instant> resolvedAt,
                                         Instant createdAt) {
        String sourceDividendDeclarationId = businessKey.substring(0, businessKey.indexOf(':'));
        String poolType = businessKey.substring(businessKey.indexOf(':') + 1);
        return new CarryForwardInstruction(
                instructionId,
                businessKey,
                sourceDividendDeclarationId,
                "source-race",
                "meeting-perth",
                "PERTH",
                Optional.of("AUSTRALIA"),
                SOURCE_START,
                1,
                poolType,
                new BigDecimal("1050.00"),
                targetRaceId,
                targetMeetingId,
                targetZone,
                poolType,
                status,
                reason,
                retryable,
                resolvedAt,
                createdAt,
                createdAt,
                null
        );
    }
}
