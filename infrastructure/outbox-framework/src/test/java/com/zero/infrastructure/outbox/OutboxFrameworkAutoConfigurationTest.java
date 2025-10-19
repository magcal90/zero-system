package com.zero.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class OutboxFrameworkAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(OutboxFrameworkAutoConfiguration.class))
            .withBean(ObjectMapper.class, ObjectMapper::new)
            .withBean(OutboxMessageRepository.class, () -> Mockito.mock(OutboxMessageRepository.class));

    @Test
    void wiresSerializerAndWriter() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(OutboxEventSerializer.class);
            assertThat(context).hasSingleBean(OutboxMessageWriter.class);
            assertThat(context).hasSingleBean(OutboxProperties.class);
        });
    }
}
