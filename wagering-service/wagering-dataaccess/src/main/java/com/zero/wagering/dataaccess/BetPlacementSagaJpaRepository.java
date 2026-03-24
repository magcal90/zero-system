package com.zero.wagering.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

interface BetPlacementSagaJpaRepository extends JpaRepository<BetPlacementSagaEntity, String> {

    Optional<BetPlacementSagaEntity> findByTicketId(String ticketId);

    List<BetPlacementSagaEntity> findByStatusAndUpdatedAtLessThanEqualOrderByUpdatedAtAsc(String status,
                                                                                            Instant updatedAt,
                                                                                            Pageable pageable);
}
