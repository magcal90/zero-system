package com.zero.infrastructure.kafka.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

class TopicDefinitionTest {

    @Test
    void buildsNewTopicWithConfigs() {
        TopicDefinition definition = new TopicDefinition("bet.events", 6, (short) 3, Map.of("retention.ms", "3600000"));

        NewTopic topic = definition.toNewTopic();

        assertThat(topic.name()).isEqualTo("bet.events");
        assertThat(topic.numPartitions()).isEqualTo(6);
        assertThat(topic.replicationFactor()).isEqualTo((short) 3);
        assertThat(topic.configs()).containsEntry("retention.ms", "3600000");
    }

    @Test
    void rejectsInvalidPartitions() {
        assertThatThrownBy(() -> new TopicDefinition("invalid", 0, (short) 1, Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
