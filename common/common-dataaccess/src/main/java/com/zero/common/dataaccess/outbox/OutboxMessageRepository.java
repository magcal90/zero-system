package com.zero.common.dataaccess.outbox;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

/**
 * Shared Spring Data repository for querying the outbox table.
 */
public interface OutboxMessageRepository extends JpaRepository<OutboxMessageEntity, UUID> {

    List<OutboxMessageEntity> findTop100ByStatusOrderByCreatedAtAsc(OutboxMessageStatus status);

    @Transactional
    @Modifying
    @Query("update OutboxMessageEntity m set m.status = :status, m.updatedAt = :updatedAt where m.id = :id")
    int updateStatus(UUID id, OutboxMessageStatus status, Instant updatedAt);
}
