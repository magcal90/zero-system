package com.zero.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;

import com.zero.common.dataaccess.outbox.OutboxMessageEntity;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OutboxMessageWriterTest {

    @Mock
    private OutboxMessageRepository repository;

    @Mock
    private OutboxEventSerializer serializer;

    private OutboxMessageWriter writer;

    @BeforeEach
    void setUp() {
        writer = new OutboxMessageWriter(repository, serializer);
    }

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
        when(serializer.serialize(envelope)).thenReturn("{\"eventId\":\"event-123\"}");

        writer.persist("WAGER", "ticket-1", envelope);

        ArgumentCaptor<OutboxMessageEntity> captor = ArgumentCaptor.forClass(OutboxMessageEntity.class);
        verify(repository).save(captor.capture());

        OutboxMessageEntity entity = captor.getValue();
        assertThat(entity.getAggregateType()).isEqualTo("WAGER");
        assertThat(entity.getAggregateId()).isEqualTo("ticket-1");
        assertThat(entity.getEventType()).isEqualTo("betting.bet.requested.v1");
        assertThat(entity.getPayload()).contains("event-123");
    }
}
