package com.zero.infrastructure.outbox;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxEventEntity;
import com.zero.common.dataaccess.outbox.OutboxEventRepository;
import com.zero.common.domain.events.EventEnvelope;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxEventWriterTest {

    private final CapturingRepository backingRepository = new CapturingRepository();
    private final OutboxEventRepository repository = backingRepository.repository();
    private final OutboxEventSerializer serializer = envelope -> "{\"eventId\":\"" + envelope.eventId() + "\"}";
    private final OutboxEventWriter writer = new OutboxEventWriter(repository, serializer, new ObjectMapper());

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

        writer.persist("wagering", "ticket-1", "zero.wagering.evt.v1", envelope);

        OutboxEventEntity entity = backingRepository.saved();
        assertThat(entity.getAggregateType()).isEqualTo("wagering");
        assertThat(entity.getAggregateId()).isEqualTo("ticket-1");
        assertThat(entity.getTopic()).isEqualTo("zero.wagering.evt.v1");
        assertThat(entity.getEventType()).isEqualTo("betting.bet.requested.v1");
        assertThat(entity.getPayload()).contains("event-123");
        assertThat(entity.getHeaders()).contains("corr-123");
    }

    private static final class CapturingRepository {
        private OutboxEventEntity saved;

        private OutboxEventRepository repository() {
            ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
            if (classLoader == null) {
                classLoader = ClassLoader.getSystemClassLoader();
            }
            return (OutboxEventRepository) Proxy.newProxyInstance(
                    classLoader,
                    new Class<?>[]{OutboxEventRepository.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "save" -> {
                            saved = (OutboxEventEntity) args[0];
                            yield saved;
                        }
                        case "findTopByOrderByCreatedAtDesc" -> Optional.ofNullable(saved);
                        case "findAll" -> saved == null ? java.util.List.of() : java.util.List.of(saved);
                        case "count" -> saved == null ? 0L : 1L;
                        case "toString" -> "CapturingOutboxEventRepository";
                        default -> throw new UnsupportedOperationException(method.getName());
                    }
            );
        }

        private OutboxEventEntity saved() {
            return saved;
        }
    }
}
