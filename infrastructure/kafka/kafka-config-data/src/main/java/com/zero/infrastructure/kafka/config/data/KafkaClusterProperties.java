package com.zero.infrastructure.kafka.config.data;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

/**
 * Shared Kafka configuration that can be bound from {@code zero.kafka.*} properties.
 * Downstream services consume this to bootstrap producer and consumer infrastructure.
 */
@ConfigurationProperties(prefix = "zero.kafka")
public class KafkaClusterProperties {

    private List<String> bootstrapServers = new ArrayList<>(List.of("localhost:9092"));
    private String clientIdPrefix = "zero-system";
    private String schemaRegistryUrl;

    @NestedConfigurationProperty
    private final SecurityProperties security = new SecurityProperties();

    @NestedConfigurationProperty
    private final ProducerProperties producer = new ProducerProperties();

    @NestedConfigurationProperty
    private final ConsumerProperties consumer = new ConsumerProperties();

    private final Map<String, TopicProperties> topics = new LinkedHashMap<>();

    public List<String> getBootstrapServers() {
        return bootstrapServers;
    }

    public void setBootstrapServers(List<String> bootstrapServers) {
        this.bootstrapServers = Objects.requireNonNullElseGet(bootstrapServers, List::of);
    }

    public String getClientIdPrefix() {
        return clientIdPrefix;
    }

    public void setClientIdPrefix(String clientIdPrefix) {
        this.clientIdPrefix = clientIdPrefix;
    }

    public String getSchemaRegistryUrl() {
        return schemaRegistryUrl;
    }

    public void setSchemaRegistryUrl(String schemaRegistryUrl) {
        this.schemaRegistryUrl = schemaRegistryUrl;
    }

    public SecurityProperties getSecurity() {
        return security;
    }

    public ProducerProperties getProducer() {
        return producer;
    }

    public ConsumerProperties getConsumer() {
        return consumer;
    }

    public Map<String, TopicProperties> getTopics() {
        return topics;
    }

    public static final class ProducerProperties {

        private boolean idempotence = true;
        private String acks = "all";
        private Duration linger = Duration.ofMillis(5);
        private int batchSize = 16_384;
        private int retries = 3;
        private boolean transactional;
        private String transactionalIdPrefix = "zero-tx-";

        public boolean isIdempotence() {
            return idempotence;
        }

        public void setIdempotence(boolean idempotence) {
            this.idempotence = idempotence;
        }

        public String getAcks() {
            return acks;
        }

        public void setAcks(String acks) {
            this.acks = acks;
        }

        public Duration getLinger() {
            return linger;
        }

        public void setLinger(Duration linger) {
            this.linger = linger;
        }

        public int getBatchSize() {
            return batchSize;
        }

        public void setBatchSize(int batchSize) {
            this.batchSize = batchSize;
        }

        public int getRetries() {
            return retries;
        }

        public void setRetries(int retries) {
            this.retries = retries;
        }

        public boolean isTransactional() {
            return transactional;
        }

        public void setTransactional(boolean transactional) {
            this.transactional = transactional;
        }

        public String getTransactionalIdPrefix() {
            return transactionalIdPrefix;
        }

        public void setTransactionalIdPrefix(String transactionalIdPrefix) {
            this.transactionalIdPrefix = transactionalIdPrefix;
        }
    }

    public static final class ConsumerProperties {

        private String groupIdPrefix = "zero";
        private Duration pollTimeout = Duration.ofSeconds(1);
        private Duration commitInterval = Duration.ofSeconds(5);
        private int concurrency = 1;
        private String autoOffsetReset = "latest";
        private boolean ackOnError;

        public String getGroupIdPrefix() {
            return groupIdPrefix;
        }

        public void setGroupIdPrefix(String groupIdPrefix) {
            this.groupIdPrefix = groupIdPrefix;
        }

        public Duration getPollTimeout() {
            return pollTimeout;
        }

        public void setPollTimeout(Duration pollTimeout) {
            this.pollTimeout = pollTimeout;
        }

        public Duration getCommitInterval() {
            return commitInterval;
        }

        public void setCommitInterval(Duration commitInterval) {
            this.commitInterval = commitInterval;
        }

        public int getConcurrency() {
            return concurrency;
        }

        public void setConcurrency(int concurrency) {
            this.concurrency = concurrency;
        }

        public String getAutoOffsetReset() {
            return autoOffsetReset;
        }

        public void setAutoOffsetReset(String autoOffsetReset) {
            this.autoOffsetReset = autoOffsetReset;
        }

        public boolean isAckOnError() {
            return ackOnError;
        }

        public void setAckOnError(boolean ackOnError) {
            this.ackOnError = ackOnError;
        }
    }

    public static final class SecurityProperties {

        private String protocol;
        private String saslMechanism;
        private String username;
        private String password;

        public String getProtocol() {
            return protocol;
        }

        public void setProtocol(String protocol) {
            this.protocol = protocol;
        }

        public String getSaslMechanism() {
            return saslMechanism;
        }

        public void setSaslMechanism(String saslMechanism) {
            this.saslMechanism = saslMechanism;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public boolean isSaslEnabled() {
            return username != null && !username.isBlank()
                    && password != null && !password.isBlank()
                    && saslMechanism != null && !saslMechanism.isBlank()
                    && protocol != null && !protocol.isBlank();
        }
    }

    public static final class TopicProperties {

        private String name;
        private Integer partitions;
        private Short replicationFactor;
        private final Map<String, String> configs = new LinkedHashMap<>();

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public Integer getPartitions() {
            return partitions;
        }

        public void setPartitions(Integer partitions) {
            this.partitions = partitions;
        }

        public Short getReplicationFactor() {
            return replicationFactor;
        }

        public void setReplicationFactor(Short replicationFactor) {
            this.replicationFactor = replicationFactor;
        }

        public Map<String, String> getConfigs() {
            return configs;
        }
    }
}
