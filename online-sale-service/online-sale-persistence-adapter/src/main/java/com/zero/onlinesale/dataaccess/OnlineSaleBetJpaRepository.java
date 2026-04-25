package com.zero.onlinesale.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OnlineSaleBetJpaRepository extends JpaRepository<OnlineSaleBetEntity, UUID> {

    Optional<OnlineSaleBetEntity> findByRequestId(String requestId);

    Optional<OnlineSaleBetEntity> findByCorrelationId(String correlationId);
}
