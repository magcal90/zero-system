package com.zero.wagering.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface TicketJpaRepository extends JpaRepository<TicketEntity, String> {

    Optional<TicketEntity> findByRequestId(String requestId);
}
