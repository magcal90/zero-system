package com.zero.infrastructure.kafka.consumer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;

class KafkaConsumerAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(KafkaConsumerAutoConfiguration.class))
            .withPropertyValues(
                    "zero.kafka.bootstrap-servers[0]=localhost:9092",
                    "zero.kafka.topics.bet-events.name=bet.events",
                    "zero.kafka.topics.bet-events.partitions=3",
                    "zero.kafka.topics.bet-events.replication-factor=1"
            );

    @Test
    void registersConsumerInfrastructure() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(KafkaAdmin.class);
            assertThat(context).hasSingleBean(ConsumerFactory.class);
            assertThat(context).hasSingleBean(ConcurrentKafkaListenerContainerFactory.class);
        });
    }
}
