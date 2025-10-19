package com.zero.infrastructure.kafka.model;

import java.util.Objects;

/**
 * Declares a logical consumer binding (topic + consumer group) that services can
 * register with a listener container.
 */
public record ConsumerEndpoint(String id,
                               String topic,
                               String groupId,
                               int concurrency) {

    public ConsumerEndpoint {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(topic, "topic");
        Objects.requireNonNull(groupId, "groupId");
        if (concurrency <= 0) {
            throw new IllegalArgumentException("concurrency must be > 0");
        }
    }
}
