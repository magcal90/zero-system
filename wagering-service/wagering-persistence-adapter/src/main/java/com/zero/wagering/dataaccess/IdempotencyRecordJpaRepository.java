package com.zero.wagering.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

interface IdempotencyRecordJpaRepository extends JpaRepository<IdempotencyRecordEntity, IdempotencyRecordId> {
}
