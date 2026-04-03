package com.zero.common.application.resilience;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ResilienceAutoConfigurationTest {

    @Test
    void configuresDefaultCircuitBreakerSettings() {
        ResilienceAutoConfiguration configuration = new ResilienceAutoConfiguration();
        Resilience4JCircuitBreakerFactory factory = mock(Resilience4JCircuitBreakerFactory.class);

        configuration.zeroResilienceCustomizer().customize(factory);

        verify(factory).configureDefault(any());
    }
}
