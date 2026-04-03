package com.zero.pool.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

interface PendingBetJpaRepository extends JpaRepository<PendingBetEntity, String> {

    java.util.Optional<PendingBetEntity> findByTicketId(String ticketId);
}
