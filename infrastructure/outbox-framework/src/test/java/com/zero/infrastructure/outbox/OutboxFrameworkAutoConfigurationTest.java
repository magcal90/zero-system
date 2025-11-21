package com.zero.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class OutboxFrameworkAutoConfigurationTest {

    private final OutboxFrameworkAutoConfiguration configuration = new OutboxFrameworkAutoConfiguration();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final TestOutboxRepository repository = new TestOutboxRepository();

    @Test
    void createsSerializerAndWriter() {
        OutboxEventSerializer serializer = configuration.outboxEventSerializer(objectMapper);
        OutboxMessageWriter writer = configuration.outboxMessageWriter(repository, serializer);

        assertThat(serializer).isInstanceOf(JacksonOutboxEventSerializer.class);
        assertThat(writer).isNotNull();
    }
}
