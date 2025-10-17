package com.zero.infrastructure.kafka.consumer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import com.zero.infrastructure.kafka.config.data.KafkaClusterProperties;
import com.zero.infrastructure.kafka.config.data.KafkaClusterProperties.ConsumerProperties;
import com.zero.infrastructure.kafka.config.data.KafkaClusterProperties.SecurityProperties;
import com.zero.infrastructure.kafka.config.data.KafkaClusterProperties.TopicProperties;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.listener.ContainerProperties;

/**
 * Auto-configuration that centralises Kafka consumer wiring.
 */
@AutoConfiguration
@ConditionalOnClass(ConcurrentKafkaListenerContainerFactory.class)
@EnableConfigurationProperties(KafkaClusterProperties.class)
public class KafkaConsumerAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public KafkaAdmin kafkaAdmin(KafkaClusterProperties properties) {
        Map<String, Object> config = new HashMap<>();
        applyBootstrapServers(config, properties.getBootstrapServers());
        applySecurity(config, properties.getSecurity());
        return new KafkaAdmin(config);
    }

    @Bean
    @ConditionalOnMissingBean
    public ConsumerFactory<String, byte[]> kafkaConsumerFactory(KafkaClusterProperties properties) {
        Map<String, Object> config = new HashMap<>();
        applyBootstrapServers(config, properties.getBootstrapServers());

        ConsumerProperties consumer = properties.getConsumer();
        config.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        config.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        config.put(ConsumerConfig.CLIENT_ID_CONFIG, properties.getClientIdPrefix() + "-consumer");
        config.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, consumer.getAutoOffsetReset());
        config.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        config.put(ConsumerConfig.GROUP_ID_CONFIG, consumer.getGroupIdPrefix() + "-default");

        applySecurity(config, properties.getSecurity());

        return new DefaultKafkaConsumerFactory<>(config);
    }

    @Bean
    @ConditionalOnMissingBean(name = "kafkaListenerContainerFactory")
    public ConcurrentKafkaListenerContainerFactory<String, byte[]> kafkaListenerContainerFactory(
            ConsumerFactory<String, byte[]> consumerFactory,
            KafkaClusterProperties properties) {

        ConcurrentKafkaListenerContainerFactory<String, byte[]> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setConcurrency(Math.max(1, properties.getConsumer().getConcurrency()));
        ContainerProperties containerProperties = factory.getContainerProperties();
        containerProperties.setPollTimeout(properties.getConsumer().getPollTimeout().toMillis());
        containerProperties.setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        return factory;
    }

    @Bean
    @ConditionalOnProperty(prefix = "zero.kafka", name = "topics")
    public KafkaAdmin.NewTopics kafkaTopics(KafkaClusterProperties properties) {
        List<NewTopic> topics = properties.getTopics()
                .values()
                .stream()
                .map(KafkaConsumerAutoConfiguration::toNewTopic)
                .collect(Collectors.toList());
        return new KafkaAdmin.NewTopics(topics.toArray(NewTopic[]::new));
    }

    private static void applyBootstrapServers(Map<String, Object> config, List<String> bootstrapServers) {
        if (bootstrapServers == null || bootstrapServers.isEmpty()) {
            throw new IllegalStateException("At least one Kafka bootstrap server must be configured via zero.kafka.bootstrap-servers");
        }
        config.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, String.join(",", bootstrapServers));
    }

    private static void applySecurity(Map<String, Object> config, SecurityProperties security) {
        if (security == null || !security.isSaslEnabled()) {
            return;
        }
        config.put(CommonClientConfigs.SECURITY_PROTOCOL_CONFIG, security.getProtocol());
        config.put(SaslConfigs.SASL_MECHANISM, security.getSaslMechanism());
        String jaas = String.format(
                "org.apache.kafka.common.security.plain.PlainLoginModule required username=\"%s\" password=\"%s\";",
                Objects.requireNonNull(security.getUsername(), "username"),
                Objects.requireNonNull(security.getPassword(), "password")
        );
        config.put(SaslConfigs.SASL_JAAS_CONFIG, jaas);
    }

    private static NewTopic toNewTopic(TopicProperties spec) {
        String name = Objects.requireNonNull(spec.getName(), "topic name must be provided");
        int partitions = Objects.requireNonNullElse(spec.getPartitions(), 1);
        short replicationFactor = Objects.requireNonNullElse(spec.getReplicationFactor(), (short) 1);

        TopicBuilder builder = TopicBuilder.name(name)
                .partitions(partitions)
                .replicas(replicationFactor);
        spec.getConfigs().forEach(builder::config);
        return builder.build();
    }
}
