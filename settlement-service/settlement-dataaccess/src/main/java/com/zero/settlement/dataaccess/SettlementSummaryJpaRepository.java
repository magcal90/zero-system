package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SettlementSummaryJpaRepository extends JpaRepository<SettlementSummaryEntity, String> {

    Optional<SettlementSummaryEntity> findTopByPoolIdOrderByCompletedAtDesc(String poolId);
}
