package com.zero.notification.application.config;

import com.fasterxml.jackson.annotation.JsonInclude; // Annotations stay in com.fasterxml
import tools.jackson.databind.SerializationFeature; // Databind moves to tools.jackson
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JacksonConfig {

    @Bean
    public JsonMapperBuilderCustomizer jsonCustomizer() {
        return builder -> builder
                // 1. Pretty-prints the JSON output
                .enable(SerializationFeature.INDENT_OUTPUT)

                // 2. Prevents errors when serializing empty objects
                .disable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
                // New Jackson 3 syntax:
                .changeDefaultPropertyInclusion(include ->
                        include.withValueInclusion(JsonInclude.Include.NON_NULL));
    }
}
