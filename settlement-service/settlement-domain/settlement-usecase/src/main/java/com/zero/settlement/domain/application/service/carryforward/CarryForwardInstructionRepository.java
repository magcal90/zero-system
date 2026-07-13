package com.zero.settlement.domain.application.service.carryforward;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CarryForwardInstructionRepository {

    Optional<CarryForwardInstruction> findByBusinessKey(String businessKey);

    CarryForwardInstruction saveNew(CarryForwardInstruction instruction);

    CarryForwardInstruction updateResolution(CarryForwardInstruction instruction);

    List<CarryForwardInstruction> findRetryableUnresolved();

    List<CarryForwardInstruction> findBySourceDividendDeclarationId(String sourceDividendDeclarationId);

    default List<CarryForwardInstruction> findBySourceDividendDeclarationIds(
            Collection<String> sourceDividendDeclarationIds) {
        if (sourceDividendDeclarationIds == null || sourceDividendDeclarationIds.isEmpty()) {
            return List.of();
        }
        return sourceDividendDeclarationIds.stream()
                .distinct()
                .flatMap(sourceDividendDeclarationId ->
                        findBySourceDividendDeclarationId(sourceDividendDeclarationId).stream())
                .toList();
    }
}
