package com.zero.infrastructure.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configuration for the shared transactional outbox helper beans.
 */
@AutoConfiguration
@EnableConfigurationProperties(OutboxProperties.class)
public class OutboxFrameworkAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public OutboxEventSerializer outboxEventSerializer(ObjectMapper objectMapper) {
        return new JacksonOutboxEventSerializer(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBean(OutboxMessageRepository.class)
    public OutboxMessageWriter outboxMessageWriter(OutboxMessageRepository repository,
                                                   OutboxEventSerializer serializer) {
        return new OutboxMessageWriter(repository, serializer);
    }
}
