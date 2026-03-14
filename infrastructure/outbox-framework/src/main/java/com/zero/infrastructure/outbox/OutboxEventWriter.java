package com.zero.infrastructure.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxEventEntity;
import com.zero.common.dataaccess.outbox.OutboxEventRepository;
import com.zero.common.domain.events.EventEnvelope;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Persists envelopes to the canonical Debezium-compatible outbox table.
 */
public class OutboxEventWriter {

    private final OutboxEventRepository repository;
    private final OutboxEventSerializer serializer;
    private final ObjectMapper objectMapper;

    public OutboxEventWriter(OutboxEventRepository repository,
                             OutboxEventSerializer serializer,
                             ObjectMapper objectMapper) {
        this.repository = repository;
        this.serializer = serializer;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void persist(String aggregateType, String aggregateId, String topic, EventEnvelope<?> envelope) {
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.setAggregateType(aggregateType);
        entity.setAggregateId(aggregateId);
        entity.setEventType(envelope.eventType());
        entity.setTopic(topic);
        entity.setPayload(serializer.serialize(envelope));
        entity.setHeaders(toJson(headers(envelope)));
        entity.setCreatedAt(resolveCreatedAt(envelope));
        repository.save(entity);
    }

    private Instant resolveCreatedAt(EventEnvelope<?> envelope) {
        return envelope.producedAt() != null ? envelope.producedAt() : envelope.occurredAt();
    }

    private Map<String, Object> headers(EventEnvelope<?> envelope) {
        Map<String, Object> headers = new LinkedHashMap<>();
        headers.put("eventId", envelope.eventId());
        headers.put("correlationId", envelope.correlationId());
        headers.put("causationId", envelope.causationId().orElse(null));
        headers.put("tenantId", envelope.tenantId().orElse(null));
        headers.put("partitionKey", envelope.partitionKey().orElse(null));
        headers.put("schemaRef", envelope.schemaRef().orElse(null));
        headers.put("schemaVersion", envelope.schemaVersion().orElse(null));
        if (!envelope.metadata().isEmpty()) {
            headers.put("metadata", envelope.metadata());
        }
        return headers;
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize outbox headers", ex);
        }
    }
}
