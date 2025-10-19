package com.zero.infrastructure.kafka.model;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Describes a Kafka topic so services can declare desired topology at startup.
 */
public record TopicDefinition(String name,
                              int partitions,
                              short replicationFactor,
                              Map<String, String> configs) {

    public TopicDefinition {
        Objects.requireNonNull(name, "name");
        if (partitions <= 0) {
            throw new IllegalArgumentException("partitions must be > 0");
        }
        if (replicationFactor <= 0) {
            throw new IllegalArgumentException("replicationFactor must be > 0");
        }
        configs = configs == null ? Collections.emptyMap() : Map.copyOf(configs);
    }

    public NewTopic toNewTopic() {
        TopicBuilder builder = TopicBuilder.name(name)
                .partitions(partitions)
                .replicas(replicationFactor);
        configs.forEach(builder::config);
        return builder.build();
    }
}
