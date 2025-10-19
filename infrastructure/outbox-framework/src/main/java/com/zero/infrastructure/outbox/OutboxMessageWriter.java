package com.zero.infrastructure.outbox;

import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists envelopes to the shared transactional outbox table.
 */
public class OutboxMessageWriter {

    private final OutboxMessageRepository repository;
    private final OutboxEventSerializer serializer;

    public OutboxMessageWriter(OutboxMessageRepository repository,
                               OutboxEventSerializer serializer) {
        this.repository = repository;
        this.serializer = serializer;
    }

    @Transactional
    public void persist(String aggregateType, String aggregateId, EventEnvelope<?> envelope) {
        OutboxMessageEntity entity = new OutboxMessageEntity();
        entity.setAggregateType(aggregateType);
        entity.setAggregateId(aggregateId);
        entity.setEventType(envelope.eventType());
        entity.setPayload(serializer.serialize(envelope));
        repository.save(entity);
    }
}
