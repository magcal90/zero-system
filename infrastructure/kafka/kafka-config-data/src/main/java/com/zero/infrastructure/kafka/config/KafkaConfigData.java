package com.zero.infrastructure.kafka.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Shared configuration properties that drive the Kafka producer and consumer infrastructure.
 */
@Validated
@ConfigurationProperties(prefix = "kafka")
public class KafkaConfigData {

    /**
     * Comma separated list of bootstrap servers.
     */
    private String bootstrapServers = "localhost:9092";

    /**
     * Client id prefix used by both producers and consumers.
     */
    private String clientId = "zero-system";

    private final Producer producer = new Producer();
    private final Consumer consumer = new Consumer();

    public String getBootstrapServers() {
        return bootstrapServers;
    }

    public void setBootstrapServers(String bootstrapServers) {
        this.bootstrapServers = bootstrapServers;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public Producer getProducer() {
        return producer;
    }

    public Consumer getConsumer() {
        return consumer;
    }

    public static final class Producer {

        /**
         * Acknowledgement strategy for producers (all, 1, 0).
         */
        private String acks = "all";

        /**
         * Compression type applied to outbound messages.
         */
        private String compressionType = "snappy";

        private int retries = 3;
        private Duration retryBackoff = Duration.ofMillis(1000);
        private int lingerMs = 5;
        private int batchSize = 16_384;

        public String getAcks() {
            return acks;
        }

        public void setAcks(String acks) {
            this.acks = acks;
        }

        public String getCompressionType() {
            return compressionType;
        }

        public void setCompressionType(String compressionType) {
            this.compressionType = compressionType;
        }

        public int getRetries() {
            return retries;
        }

        public void setRetries(int retries) {
            this.retries = retries;
        }

        public Duration getRetryBackoff() {
            return retryBackoff;
        }

        public void setRetryBackoff(@DefaultValue("PT1S") Duration retryBackoff) {
            this.retryBackoff = retryBackoff;
        }

        public int getLingerMs() {
            return lingerMs;
        }

        public void setLingerMs(int lingerMs) {
            this.lingerMs = lingerMs;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }
    }

    public static final class Consumer {

        /**
         * Default consumer group id.
         */
        private String groupId = "zero-consumers";

        private String autoOffsetReset = "earliest";

        private boolean enableAutoCommit = false;

        private boolean isolationCommitted = true;

        private int concurrency = 3;

        private Duration pollTimeout = Duration.ofMillis(1500);

        public String getGroupId() {
            return groupId;
        }

        public void setGroupId(String groupId) {
            this.groupId = groupId;
        }

        public String getAutoOffsetReset() {
            return autoOffsetReset;
        }

        public void setAutoOffsetReset(String autoOffsetReset) {
            this.autoOffsetReset = autoOffsetReset;
        }

        public boolean isEnableAutoCommit() {
            return enableAutoCommit;
        }

        public void setEnableAutoCommit(boolean enableAutoCommit) {
            this.enableAutoCommit = enableAutoCommit;
        }

        public boolean isIsolationCommitted() {
            return isolationCommitted;
        }

        public void setIsolationCommitted(boolean isolationCommitted) {
            this.isolationCommitted = isolationCommitted;
        }

        public int getConcurrency() {
            return concurrency;
        }

        public void setConcurrency(int concurrency) {
            this.concurrency = concurrency;
        }

        public Duration getPollTimeout() {
            return pollTimeout;
        }

        public void setPollTimeout(Duration pollTimeout) {
            this.pollTimeout = pollTimeout;
        }
    }
}
