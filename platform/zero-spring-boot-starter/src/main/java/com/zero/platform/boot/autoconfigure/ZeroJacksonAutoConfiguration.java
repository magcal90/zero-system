package com.zero.platform.boot.autoconfigure;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(JsonMapperBuilderCustomizer.class)
public class ZeroJacksonAutoConfiguration {

    public ZeroJacksonAutoConfiguration() {
    }

    @Bean
    public JsonMapperBuilderCustomizer zeroJsonMapperBuilderCustomizer() {
        return builder -> {
        };
    }
}
