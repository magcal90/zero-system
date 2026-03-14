package com.zero.common.application.messaging;

import com.zero.common.application.schema.ContractViolationException;
import com.zero.common.application.schema.DefaultPayloadValidator;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Auto-configuration for messaging utilities shared across services.
 */
@Configuration
public class MessagingAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public EnvelopeValidator envelopeValidator() {
        return new EnvelopeValidator();
    }

    @Bean
    @ConditionalOnMissingBean
    public PayloadValidator payloadValidator() {
        return new DefaultPayloadValidator();
    }

    @Bean
    @ConditionalOnMissingBean
    public JsonEventEnvelopeReader jsonEventEnvelopeReader(ObjectMapper objectMapper) {
        return new JsonEventEnvelopeReader(objectMapper);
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
