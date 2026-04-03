package com.zero.wagering.dataaccess;

import com.zero.wagering.domain.application.service.IdempotencyRecord;
import com.zero.wagering.domain.application.service.IdempotencyRecordRepository;
import com.zero.wagering.domain.application.service.TicketStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Repository
class JpaIdempotencyRecordRepository implements IdempotencyRecordRepository {

    private final IdempotencyRecordJpaRepository repository;

    JpaIdempotencyRecordRepository(IdempotencyRecordJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public boolean reserve(String requestId, String accountId, Instant expiresAt) {
        try {
            repository.save(new IdempotencyRecordEntity(
                    new IdempotencyRecordId(requestId, accountId),
                    null,
                    null,
                    expiresAt,
                    Instant.now()
            ));
            return true;
        } catch (DataIntegrityViolationException ex) {
            return false;
        }
    }

    @Override
    public Optional<IdempotencyRecord> find(String requestId, String accountId) {
        return repository.findById(new IdempotencyRecordId(requestId, accountId))
                .map(entity -> new IdempotencyRecord(
                        entity.getId().requestId(),
                        entity.getId().accountId(),
                        entity.getTicketId(),
                        entity.getStatus() != null ? TicketStatus.valueOf(entity.getStatus()) : null,
                        entity.getUpdatedAt()
                ));
    }

    @Override
    @Transactional
    public void update(String requestId,
                       String accountId,
                       String ticketId,
                       TicketStatus status,
                       Instant updatedAt) {
        repository.findById(new IdempotencyRecordId(requestId, accountId)).ifPresent(entity -> {
            entity.setTicketId(ticketId);
            entity.setStatus(status != null ? status.name() : null);
            entity.setUpdatedAt(updatedAt);
        });
    }
}
