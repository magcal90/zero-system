package com.zero.infrastructure.kafka.model;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simple container that maps logical topic identifiers to their runtime characteristics.
 */
@Validated
@ConfigurationProperties(prefix = "kafka.topics")
public class KafkaTopicsProperties {

    private Map<String, TopicDefinition> definitions = new LinkedHashMap<>();

    public Map<String, TopicDefinition> getDefinitions() {
        return definitions;
    }

    public void setDefinitions(Map<String, TopicDefinition> definitions) {
        this.definitions = definitions;
    }

    public static class TopicDefinition {

        private String name;
        private int partitions = 3;
        private short replicas = 1;
        private boolean autoCreate = false;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getPartitions() {
            return partitions;
        }

        public void setPartitions(int partitions) {
            this.partitions = partitions;
        }

        public short getReplicas() {
            return replicas;
        }

        public void setReplicas(short replicas) {
            this.replicas = replicas;
        }

        public boolean isAutoCreate() {
            return autoCreate;
        }

        public void setAutoCreate(boolean autoCreate) {
            this.autoCreate = autoCreate;
        }
    }
}
