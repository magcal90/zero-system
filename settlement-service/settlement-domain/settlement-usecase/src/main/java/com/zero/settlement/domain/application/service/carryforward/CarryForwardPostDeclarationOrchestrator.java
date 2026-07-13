package com.zero.settlement.domain.application.service.carryforward;

import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

@Service
public class CarryForwardPostDeclarationOrchestrator {

    private final CarryForwardRaceScheduleProjectionRepository raceScheduleRepository;
    private final ResolveCarryForwardTargetUseCase resolveCarryForwardTargetUseCase;

    public CarryForwardPostDeclarationOrchestrator(CarryForwardRaceScheduleProjectionRepository raceScheduleRepository,
                                                   ResolveCarryForwardTargetUseCase resolveCarryForwardTargetUseCase) {
        this.raceScheduleRepository = Objects.requireNonNull(raceScheduleRepository, "raceScheduleRepository");
        this.resolveCarryForwardTargetUseCase = Objects.requireNonNull(resolveCarryForwardTargetUseCase, "resolveCarryForwardTargetUseCase");
    }

    public Optional<CarryForwardInstruction> process(CarryForwardDividendDeclaredData event) {
        Objects.requireNonNull(event, "event");
        if (!shouldProcess(event)) {
            return Optional.empty();
        }
        CarryForwardRaceScheduleProjection sourceRace = raceScheduleRepository.findByRaceId(event.sourceRaceId())
                .orElseThrow(() -> new IllegalStateException(
                        "carry-forward source race schedule is not projected for raceId=" + event.sourceRaceId()));
        return Optional.of(resolveCarryForwardTargetUseCase.resolve(new CarryForwardTargetRequest(
                event.sourceDividendDeclarationId(),
                event.sourceRaceId(),
                sourceRace.meetingId(),
                sourceRace.meetingCode(),
                sourceRace.scheduledStartTime(),
                sourceRace.raceNumber(),
                sourceRace.zone(),
                event.poolType(),
                event.carryForwardAmount()
        )));
    }

    private boolean shouldProcess(CarryForwardDividendDeclaredData event) {
        return event.carryForwardAmount().signum() > 0 && isActiveJackpotProduct(event.poolType());
    }

    private boolean isActiveJackpotProduct(String poolType) {
        return switch (poolType.trim().toUpperCase(Locale.ROOT)) {
            case "TIERCE", "TCE", "TRIO", "TRO", "TRI", "QUARTET", "QTT" -> true;
            default -> false;
        };
    }
}
