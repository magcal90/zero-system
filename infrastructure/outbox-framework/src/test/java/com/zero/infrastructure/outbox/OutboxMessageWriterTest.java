package com.zero.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.dataaccess.outbox.OutboxMessageStatus;
import com.zero.common.domain.events.EventEnvelope;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

class OutboxMessageWriterTest {

    private final InMemoryOutboxRepository repository = new InMemoryOutboxRepository();
    private final OutboxEventSerializer serializer = envelope -> "{\"eventId\":\"" + envelope.eventId() + "\"}";
    private final OutboxMessageWriter writer = new OutboxMessageWriter(repository, serializer);

    @Test
    void persistsEnvelopeToRepository() {
        EventEnvelope<String> envelope = new EventEnvelope<>(
                "event-123",
                "betting.bet.requested.v1",
                "v1",
                Instant.EPOCH,
                "corr-123",
                "test-service",
                "payload"
        );

        writer.persist("WAGER", "ticket-1", envelope);

        OutboxMessageEntity entity = repository.getSaved();
        assertThat(entity).isNotNull();
        assertThat(entity.getAggregateType()).isEqualTo("WAGER");
        assertThat(entity.getAggregateId()).isEqualTo("ticket-1");
        assertThat(entity.getEventType()).isEqualTo("betting.bet.requested.v1");
        assertThat(entity.getPayload()).contains("event-123");
    }
}
