package com.zero.infrastructure.kafka.producer;

import static org.assertj.core.api.Assertions.assertThat;

import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.infrastructure.kafka.config.data.KafkaClusterProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.kafka.core.KafkaTemplate;

class KafkaProducerAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(KafkaProducerAutoConfiguration.class))
            .withPropertyValues("zero.kafka.bootstrap-servers[0]=localhost:9092");

    @Test
    void registersKafkaInfrastructureBeans() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(KafkaClusterProperties.class);
            assertThat(context).hasSingleBean(KafkaTemplate.class);
            assertThat(context).hasSingleBean(KafkaEventPublisher.class);
        });
    }
}
