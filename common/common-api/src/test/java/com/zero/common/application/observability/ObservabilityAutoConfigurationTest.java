package com.zero.common.application.observability;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.StandardEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class ObservabilityAutoConfigurationTest {

    @Test
    void appliesServiceNameTags() {
        ObservabilityAutoConfiguration configuration = new ObservabilityAutoConfiguration();
        ObservabilityProperties properties = new ObservabilityProperties();
        properties.setServiceName("zero-default");
        StandardEnvironment environment = new StandardEnvironment();
        environment.getSystemProperties().put("spring.application.name", "wagering-service");

        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        configuration.commonTagsCustomizer(environment, properties).customize(registry);

        registry.counter("test").increment();

        assertThat(registry.get("test").tags("service", "wagering-service").counter()).isNotNull();
    }
}
