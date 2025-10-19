package com.zero.pool.messaging;

import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class PoolRegistrationConsumerTest {

    private KafkaEventPublisherMock publisher;
    private KafkaPoolRegistrationEventPublisher eventPublisher;
    private PoolRegistrationConsumer consumer;

    @BeforeEach
    void setUp() {
        publisher = new KafkaEventPublisherMock();
        eventPublisher = new KafkaPoolRegistrationEventPublisher(publisher);
        PoolRegistrationStateStore store = new PoolRegistrationStateStore();
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        PayloadValidator payloadValidator = new PayloadValidator(resolver) {
            @Override
            public void validate(String schemaReference, Object payload) {
                // no-op for unit test
            }
        };
        consumer = new PoolRegistrationConsumer(
                store,
                eventPublisher,
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void publishesAcceptedAndTotalsEvents() {
        PoolRegistrationRequestedData command = sampleCommand("bet-1");
        EventEnvelope<PoolRegistrationRequestedData> envelope = new EventEnvelope<>(
                "event-1",
                "pool.register.requested.v1",
                "v1",
                command.receivedAt(),
                command.betId(),
                "wagering-service",
                command
        );

        consumer.onMessage(envelope);

        assertEquals(3, publisher.publishedTopics.size());
        assertEquals("pool.events", publisher.publishedTopics.get(0));
        assertEquals("pool.register.accepted.v1", publisher.eventTypes.get(0));
        assertEquals("bet.registered", publisher.publishedTopics.get(1));
        assertEquals("betting.bet.registered.v1", publisher.eventTypes.get(1));
        assertEquals("pool.events", publisher.publishedTopics.get(2));
        assertEquals("pool.totals.updated.v1", publisher.eventTypes.get(2));
    }

    @Test
    void publishesRejectedOnDuplicateBet() {
        PoolRegistrationRequestedData command = sampleCommand("bet-dup");
        EventEnvelope<PoolRegistrationRequestedData> envelope = new EventEnvelope<>(
                "event-1",
                "pool.register.requested.v1",
                "v1",
                command.receivedAt(),
                command.betId(),
                "wagering-service",
                command
        );

        consumer.onMessage(envelope);
        consumer.onMessage(envelope);

        assertTrue(publisher.eventTypes.contains("pool.register.rejected.v1"));
    }

    private PoolRegistrationRequestedData sampleCommand(String betId) {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                null
        );
        return new PoolRegistrationRequestedData(
                "ticket-1",
                betId,
                "acct-1",
                "pool-1",
                "race-1",
                BetPoolType.WIN,
                List.of(selection),
                BigDecimal.ONE,
                BigDecimal.ONE,
                1,
                BigDecimal.valueOf(5),
                "ONLINE",
                "HKD",
                Instant.parse("2025-01-01T00:00:00Z")
        );
    }

    private static final class KafkaEventPublisherMock extends com.zero.common.application.messaging.KafkaEventPublisher {

        private final java.util.List<String> publishedTopics = new java.util.ArrayList<>();
        private final java.util.List<String> eventTypes = new java.util.ArrayList<>();

        KafkaEventPublisherMock() {
            super(mock(KafkaTemplate.class), null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            publishedTopics.add(topic);
            eventTypes.add(envelope.eventType());
        }
    }
}
