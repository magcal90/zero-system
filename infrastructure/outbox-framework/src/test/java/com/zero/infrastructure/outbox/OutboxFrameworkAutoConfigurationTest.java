package com.zero.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class OutboxFrameworkAutoConfigurationTest {

    private final OutboxFrameworkAutoConfiguration configuration = new OutboxFrameworkAutoConfiguration();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final InMemoryOutboxRepository repository = new InMemoryOutboxRepository();

    @Test
    void createsSerializerAndWriter() {
        OutboxEventSerializer serializer = configuration.outboxEventSerializer(objectMapper);
        OutboxMessageWriter writer = configuration.outboxMessageWriter(repository, serializer);

        assertThat(serializer).isInstanceOf(JacksonOutboxEventSerializer.class);
        assertThat(writer).isNotNull();
    }
}
