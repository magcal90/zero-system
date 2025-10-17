package com.zero.wagering.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface BetPlacementSagaJpaRepository extends JpaRepository<BetPlacementSagaEntity, String> {

    Optional<BetPlacementSagaEntity> findByTicketId(String ticketId);
}
