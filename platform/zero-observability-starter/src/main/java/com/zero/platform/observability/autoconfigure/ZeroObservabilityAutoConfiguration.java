package com.zero.platform.observability.autoconfigure;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.config.MeterFilter;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.aop.ObservedAspect;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.env.Environment;

@AutoConfiguration
@ConditionalOnClass(MeterRegistry.class)
public class ZeroObservabilityAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "zeroPlatformCommonTagsCustomizer")
    public MeterFilter zeroPlatformCommonTagsCustomizer(Environment environment) {
        String appName = environment.getProperty("spring.application.name", "unknown-service");
        String env = environment.getProperty("zero.observability.environment", "local");
        return MeterFilter.commonTags(Tags.of(
                "service", appName,
                "application", appName,
                "env", env
        ));
    }

    @Bean
    @ConditionalOnClass(ObservedAspect.class)
    @ConditionalOnMissingBean
    public ObservedAspect observedAspect(ObservationRegistry observationRegistry) {
        return new ObservedAspect(observationRegistry);
    }

    @Bean
    @ConditionalOnClass(OpenTelemetryAppender.class)
    @ConditionalOnMissingBean(name = "zeroOpenTelemetryLogbackInstaller")
    public SmartInitializingSingleton zeroOpenTelemetryLogbackInstaller(OpenTelemetry openTelemetry) {
        return () -> OpenTelemetryAppender.install(openTelemetry);
    }
}
