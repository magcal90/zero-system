package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.CarryForwardResolutionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

interface CarryForwardInstructionJpaRepository extends JpaRepository<CarryForwardInstructionEntity, String> {

    Optional<CarryForwardInstructionEntity> findByBusinessKey(String businessKey);

    List<CarryForwardInstructionEntity> findByRetryableTrueAndResolutionStatusNotIn(
            Collection<CarryForwardResolutionStatus> statuses);

    List<CarryForwardInstructionEntity> findBySourceDividendDeclarationIdOrderByCreatedAtAsc(
            String sourceDividendDeclarationId);

    List<CarryForwardInstructionEntity> findBySourceDividendDeclarationIdInOrderByCreatedAtAsc(
            Collection<String> sourceDividendDeclarationIds);
}
