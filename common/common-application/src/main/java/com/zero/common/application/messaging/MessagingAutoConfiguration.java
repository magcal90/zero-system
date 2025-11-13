package com.zero.common.application.messaging;

import com.zero.common.application.schema.ContractViolationException;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryProperties;
import com.zero.common.application.schema.SchemaRegistryResolver;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Auto-configuration for messaging utilities shared across services.
 */
@Configuration
@EnableConfigurationProperties(SchemaRegistryProperties.class)
public class MessagingAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public EnvelopeValidator envelopeValidator() {
        return new EnvelopeValidator();
    }

    @Bean
    @ConditionalOnMissingBean
    public SchemaRegistryResolver schemaRegistryResolver(SchemaRegistryProperties properties) {
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        resolver.setBasePath(properties.getBasePath().toString());
        return resolver;
    }

    @Bean
    @ConditionalOnMissingBean
    public PayloadValidator payloadValidator(SchemaRegistryResolver resolver) {
        return new PayloadValidator(resolver);
    }

    @Bean
    @ConditionalOnMissingBean
    public ProtobufEventMapper protobufEventMapper() {
        return new ProtobufEventMapper();
    }

    @Bean
    @ConditionalOnMissingBean
    public ProtobufEnvelopeMapper protobufEnvelopeMapper(ProtobufEventMapper eventMapper) {
        return new ProtobufEnvelopeMapper(eventMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public KafkaEventPublisher kafkaEventPublisher(KafkaTemplate<String, byte[]> kafkaTemplate,
                                                   ProtobufEnvelopeMapper envelopeMapper) {
        return new KafkaEventPublisher(kafkaTemplate, envelopeMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public ContractViolationExceptionFactory contractViolationExceptionFactory() {
        return new ContractViolationExceptionFactory();
    }

    /**
     * Factory supplying consistent exception instances.
     */
    public static class ContractViolationExceptionFactory {
        public ContractViolationException create(String message) {
            return new ContractViolationException(message);
        }
    }
}
