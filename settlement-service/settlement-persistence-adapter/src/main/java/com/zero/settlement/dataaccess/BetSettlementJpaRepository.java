package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BetSettlementJpaRepository extends JpaRepository<BetSettlementEntity, Long> {

    List<BetSettlementEntity> findBySettlementIdOrderBySettledAtAsc(String settlementId);

    List<BetSettlementEntity> findByPoolIdAndDividendVersionOrderByBetIdAsc(String poolId, int dividendVersion);

    boolean existsByPoolIdAndDividendVersion(String poolId, int dividendVersion);

    Optional<BetSettlementEntity> findTopByBetIdOrderBySettledAtDesc(String betId);

    Optional<BetSettlementEntity> findTopByTicketIdOrderBySettledAtDesc(String ticketId);

    Optional<BetSettlementEntity> findTopByCorrelationIdOrderBySettledAtDesc(String correlationId);
}
