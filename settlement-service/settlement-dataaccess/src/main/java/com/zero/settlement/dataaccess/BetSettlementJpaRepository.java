package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BetSettlementJpaRepository extends JpaRepository<BetSettlementEntity, Long> {

    List<BetSettlementEntity> findBySettlementIdOrderBySettledAtAsc(String settlementId);
}
