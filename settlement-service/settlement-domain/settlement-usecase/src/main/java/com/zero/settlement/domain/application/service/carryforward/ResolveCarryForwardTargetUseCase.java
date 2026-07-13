package com.zero.settlement.domain.application.service.carryforward;

import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class ResolveCarryForwardTargetUseCase {

    private final CarryForwardInstructionRepository instructionRepository;
    private final CarryForwardTargetResolver targetResolver;
    private final Clock clock;

    public ResolveCarryForwardTargetUseCase(CarryForwardInstructionRepository instructionRepository,
                                            CarryForwardTargetResolver targetResolver,
                                            Clock clock) {
        this.instructionRepository = Objects.requireNonNull(instructionRepository, "instructionRepository");
        this.targetResolver = Objects.requireNonNull(targetResolver, "targetResolver");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public ResolveCarryForwardTargetUseCase(CarryForwardInstructionRepository instructionRepository,
                                            CarryForwardTargetResolver targetResolver) {
        this(instructionRepository, targetResolver, Clock.systemUTC());
    }

    @Transactional
    public CarryForwardInstruction resolve(CarryForwardTargetRequest request) {
        validate(request);
        return instructionRepository.findByBusinessKey(request.businessKey())
                .map(existing -> resolveExisting(existing, request))
                .orElseGet(() -> createAndResolve(request));
    }

    private CarryForwardInstruction createAndResolve(CarryForwardTargetRequest request) {
        Instant now = clock.instant();
        CarryForwardTargetResolution resolution = targetResolver.resolve(request);
        CarryForwardInstruction instruction = CarryForwardInstruction.create(
                UUID.randomUUID().toString(),
                request,
                resolution,
                now
        );
        return instructionRepository.saveNew(instruction);
    }

    private CarryForwardInstruction resolveExisting(CarryForwardInstruction existing, CarryForwardTargetRequest request) {
        if (existing.isTerminalResolved() || existing.isPendingExternalAnnouncement()) {
            return existing;
        }
        if (!(existing.resolutionStatus() == CarryForwardResolutionStatus.NO_TARGET_FOUND && existing.retryable())) {
            return existing;
        }
        CarryForwardTargetResolution resolution = targetResolver.resolve(toRetryRequest(existing, request));
        return instructionRepository.updateResolution(existing.withResolution(resolution, clock.instant()));
    }

    private CarryForwardTargetRequest toRetryRequest(CarryForwardInstruction existing, CarryForwardTargetRequest request) {
        return new CarryForwardTargetRequest(
                existing.sourceDividendDeclarationId(),
                existing.sourceRaceId(),
                existing.sourceMeetingId(),
                existing.sourceMeetingCode(),
                existing.sourceScheduledStartTime(),
                existing.sourceRaceNumber(),
                existing.sourceZone().orElse(request.sourceZone()),
                existing.poolType(),
                existing.carryForwardAmount()
        );
    }

    private void validate(CarryForwardTargetRequest request) {
        Objects.requireNonNull(request, "request");
        if (request.carryForwardAmount().signum() <= 0) {
            throw new IllegalArgumentException("carryForwardAmount must be > 0");
        }
    }
}
