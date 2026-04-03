package com.zero.notification.dataaccess.idempotency.adapter;

import com.zero.notification.dataaccess.idempotency.entity.NotificationIdempotencyEntity;
import com.zero.notification.dataaccess.idempotency.repository.NotificationIdempotencyJpaRepository;
import com.zero.notification.domain.model.NotificationChannel;
import com.zero.notification.domain.spi.NotificationIdempotencyRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Component
public class NotificationIdempotencyRepositoryAdapter implements NotificationIdempotencyRepository {

    private final NotificationIdempotencyJpaRepository repository;

    public NotificationIdempotencyRepositoryAdapter(NotificationIdempotencyJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public boolean recordFirstTrigger(String eventId, NotificationChannel channel, String recipient, Instant observedAt) {
        Instant timestamp = observedAt == null ? Instant.now() : observedAt;
        Optional<NotificationIdempotencyEntity> existing = repository.findByEventIdAndChannelAndRecipient(eventId, channel, recipient);
        if (existing.isPresent()) {
            markDuplicate(existing.get(), timestamp);
            return false;
        }
        try {
            NotificationIdempotencyEntity created = new NotificationIdempotencyEntity();
            created.setEventId(eventId);
            created.setChannel(channel);
            created.setRecipient(recipient);
            created.setFirstSeenAt(timestamp);
            created.setLastSeenAt(timestamp);
            created.setDuplicateCount(0);
            repository.save(created);
            return true;
        } catch (DataIntegrityViolationException ex) {
            // Concurrent insert: treat as duplicate and bump counters.
            NotificationIdempotencyEntity duplicate = repository.findByEventIdAndChannelAndRecipient(eventId, channel, recipient)
                    .orElseThrow(() -> ex);
            markDuplicate(duplicate, timestamp);
            return false;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<IdempotencyRecord> findByKey(String eventId, NotificationChannel channel, String recipient) {
        return repository.findByEventIdAndChannelAndRecipient(eventId, channel, recipient)
                .map(entity -> new IdempotencyRecord(
                        entity.getEventId(),
                        entity.getChannel(),
                        entity.getRecipient(),
                        entity.getFirstSeenAt(),
                        entity.getLastSeenAt(),
                        entity.getDuplicateCount()));
    }

    private void markDuplicate(NotificationIdempotencyEntity entity, Instant observedAt) {
        entity.setLastSeenAt(observedAt);
        entity.setDuplicateCount(entity.getDuplicateCount() + 1);
        repository.save(entity);
    }
}
