package com.zero.infrastructure.outbox;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.EventEnvelope;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class JacksonOutboxEventSerializerTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
    private final OutboxEventSerializer serializer = new JacksonOutboxEventSerializer(objectMapper);

    @Test
    void serializesCanonicalEnvelopeFieldsIntoPayload() {
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        "evt-123",
                        "betting.bet.placed.v1",
                        "v1",
                        Instant.parse("2026-03-13T13:40:54Z"),
                        "wagering-service",
                        "payload")
                .correlationId("req-123")
                .partitionKey("ticket-123")
                .producedAt(Instant.parse("2026-03-13T13:40:55Z"))
                .build();

        String payload = serializer.serialize(envelope);

        assertThat(payload).contains("\"eventId\":\"evt-123\"");
        assertThat(payload).contains("\"eventType\":\"betting.bet.placed.v1\"");
        assertThat(payload).contains("\"correlationId\":\"req-123\"");
        assertThat(payload).contains("\"partitionKey\":\"ticket-123\"");
    }
}
