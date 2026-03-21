package com.zero.wagering.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

interface TicketJpaRepository extends JpaRepository<TicketEntity, String> {

    Optional<TicketEntity> findByRequestId(String requestId);

    Optional<TicketEntity> findByCorrelationId(String correlationId);

    Page<TicketEntity> findByAccountIdOrderByCreatedAtDesc(String accountId, Pageable pageable);

    long countByAccountId(String accountId);

    @Query(value = """
            select * from wagering_ticket wt
            where wt.accepted_bets like concat('%\\"betId\\":\\"', :betId, '\\"%')
            limit 1
            """, nativeQuery = true)
    Optional<TicketEntity> findFirstByAcceptedBetId(@Param("betId") String betId);
}
