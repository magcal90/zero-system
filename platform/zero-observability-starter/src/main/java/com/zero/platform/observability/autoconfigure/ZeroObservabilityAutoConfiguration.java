package com.zero.platform.observability.autoconfigure;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

@AutoConfiguration
@ConditionalOnClass(MeterRegistry.class)
public class ZeroObservabilityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "zeroPlatformCommonTagsCustomizer")
    public io.micrometer.core.instrument.config.MeterFilter zeroPlatformCommonTagsCustomizer(Environment environment) {
        String appName = environment.getProperty("spring.application.name", "unknown-service");
        String env = environment.getProperty("zero.observability.environment", "local");
        return MeterFilter.commonTags(Tags.of(
                "service", appName,
                "application", appName,
                "env", env
        ));
    }
}
