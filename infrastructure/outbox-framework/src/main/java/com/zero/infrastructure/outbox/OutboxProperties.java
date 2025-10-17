package com.zero.infrastructure.outbox;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration toggles for the shared outbox framework ({@code zero.outbox.*}).
 */
@ConfigurationProperties(prefix = "zero.outbox")
public class OutboxProperties {

    private boolean enabled = true;
    private int batchSize = 100;
    private Duration pollInterval = Duration.ofSeconds(5);
    private boolean logPayloadOnError = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public Duration getPollInterval() {
        return pollInterval;
    }

    public void setPollInterval(Duration pollInterval) {
        this.pollInterval = pollInterval;
    }

    public boolean isLogPayloadOnError() {
        return logPayloadOnError;
    }

    public void setLogPayloadOnError(boolean logPayloadOnError) {
        this.logPayloadOnError = logPayloadOnError;
    }
}
