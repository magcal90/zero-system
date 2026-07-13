package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.CarryForwardInstruction;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardInstructionRepository;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardResolutionStatus;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
class JpaCarryForwardInstructionRepository implements CarryForwardInstructionRepository {

    private static final List<CarryForwardResolutionStatus> TERMINAL_STATUSES = List.of(
            CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_MEETING,
            CarryForwardResolutionStatus.RESOLVED_NEXT_RACE_SAME_ZONE,
            CarryForwardResolutionStatus.PENDING_EXTERNAL_ANNOUNCEMENT
    );

    private final CarryForwardInstructionJpaRepository repository;

    JpaCarryForwardInstructionRepository(CarryForwardInstructionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<CarryForwardInstruction> findByBusinessKey(String businessKey) {
        return repository.findByBusinessKey(businessKey).map(this::toDomain);
    }

    @Override
    public CarryForwardInstruction saveNew(CarryForwardInstruction instruction) {
        return toDomain(repository.saveAndFlush(toEntity(instruction)));
    }

    @Override
    public CarryForwardInstruction updateResolution(CarryForwardInstruction instruction) {
        CarryForwardInstructionEntity entity = repository.findById(instruction.instructionId())
                .orElseThrow(() -> new IllegalStateException("carry-forward instruction not found: "
                        + instruction.instructionId()));
        entity.updateResolution(
                instruction.targetRaceId().orElse(null),
                instruction.targetMeetingId().orElse(null),
                instruction.targetZone().orElse(null),
                instruction.targetPoolType(),
                instruction.resolutionStatus(),
                instruction.resolutionReason().orElse(null),
                instruction.retryable(),
                instruction.resolvedAt().orElse(null),
                instruction.updatedAt()
        );
        return toDomain(repository.saveAndFlush(entity));
    }

    @Override
    public List<CarryForwardInstruction> findRetryableUnresolved() {
        return repository.findByRetryableTrueAndResolutionStatusNotIn(TERMINAL_STATUSES).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<CarryForwardInstruction> findBySourceDividendDeclarationId(String sourceDividendDeclarationId) {
        return repository.findBySourceDividendDeclarationIdOrderByCreatedAtAsc(sourceDividendDeclarationId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<CarryForwardInstruction> findBySourceDividendDeclarationIds(
            Collection<String> sourceDividendDeclarationIds) {
        if (sourceDividendDeclarationIds == null || sourceDividendDeclarationIds.isEmpty()) {
            return List.of();
        }
        return repository.findBySourceDividendDeclarationIdInOrderByCreatedAtAsc(sourceDividendDeclarationIds).stream()
                .map(this::toDomain)
                .toList();
    }

    private CarryForwardInstructionEntity toEntity(CarryForwardInstruction instruction) {
        return new CarryForwardInstructionEntity(
                instruction.instructionId(),
                instruction.businessKey(),
                instruction.sourceDividendDeclarationId(),
                instruction.sourceRaceId(),
                instruction.sourceMeetingId(),
                instruction.sourceMeetingCode(),
                instruction.sourceZone().orElse(null),
                instruction.sourceScheduledStartTime(),
                instruction.sourceRaceNumber(),
                instruction.poolType(),
                instruction.carryForwardAmount(),
                instruction.targetRaceId().orElse(null),
                instruction.targetMeetingId().orElse(null),
                instruction.targetZone().orElse(null),
                instruction.targetPoolType(),
                instruction.resolutionStatus(),
                instruction.resolutionReason().orElse(null),
                instruction.retryable(),
                instruction.resolvedAt().orElse(null),
                instruction.createdAt(),
                instruction.updatedAt(),
                instruction.version()
        );
    }

    private CarryForwardInstruction toDomain(CarryForwardInstructionEntity entity) {
        return new CarryForwardInstruction(
                entity.getInstructionId(),
                entity.getBusinessKey(),
                entity.getSourceDividendDeclarationId(),
                entity.getSourceRaceId(),
                entity.getSourceMeetingId(),
                entity.getSourceMeetingCode(),
                Optional.ofNullable(entity.getSourceZone()),
                entity.getSourceScheduledStartTime(),
                entity.getSourceRaceNumber(),
                entity.getPoolType(),
                entity.getCarryForwardAmount(),
                Optional.ofNullable(entity.getTargetRaceId()),
                Optional.ofNullable(entity.getTargetMeetingId()),
                Optional.ofNullable(entity.getTargetZone()),
                entity.getTargetPoolType(),
                entity.getResolutionStatus(),
                Optional.ofNullable(entity.getResolutionReason()),
                entity.isRetryable(),
                Optional.ofNullable(entity.getResolvedAt()),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getVersion()
        );
    }
}
