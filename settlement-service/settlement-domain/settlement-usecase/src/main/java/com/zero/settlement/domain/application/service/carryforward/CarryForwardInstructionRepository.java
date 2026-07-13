package com.zero.settlement.domain.application.service.carryforward;

import java.util.List;
import java.util.Optional;

public interface CarryForwardInstructionRepository {

    Optional<CarryForwardInstruction> findByBusinessKey(String businessKey);

    CarryForwardInstruction saveNew(CarryForwardInstruction instruction);

    CarryForwardInstruction updateResolution(CarryForwardInstruction instruction);

    List<CarryForwardInstruction> findRetryableUnresolved();

    List<CarryForwardInstruction> findBySourceDividendDeclarationId(String sourceDividendDeclarationId);
}
