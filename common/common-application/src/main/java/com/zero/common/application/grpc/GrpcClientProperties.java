package com.zero.common.application.grpc;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Maps gRPC downstream endpoints to connection settings.
 */
@ConfigurationProperties(prefix = "zero.grpc")
public class GrpcClientProperties {

    private Duration deadline = Duration.ofSeconds(5);
    private final Map<String, Endpoint> endpoints = new HashMap<>();

    public Duration getDeadline() {
        return deadline;
    }

    public void setDeadline(Duration deadline) {
        this.deadline = deadline;
    }

    public Map<String, Endpoint> getEndpoints() {
        return endpoints;
    }

    public static class Endpoint {
        private String target;
        private boolean enableRetry = true;

        public String getTarget() {
            return target;
        }

        public void setTarget(String target) {
            this.target = target;
        }

        public boolean isEnableRetry() {
            return enableRetry;
        }

        public void setEnableRetry(boolean enableRetry) {
            this.enableRetry = enableRetry;
        }
    }
}
