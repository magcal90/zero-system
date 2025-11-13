package com.zero.infrastructure.kafka.producer;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.infrastructure.kafka.config.data.KafkaClusterProperties;
import com.zero.infrastructure.kafka.config.data.KafkaClusterProperties.ProducerProperties;
import com.zero.infrastructure.kafka.config.data.KafkaClusterProperties.SecurityProperties;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SaslConfigs;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

/**
 * Auto-configuration wiring for Kafka producers and the shared {@link KafkaEventPublisher}.
 */
@AutoConfiguration
@ConditionalOnClass(KafkaTemplate.class)
@EnableConfigurationProperties(KafkaClusterProperties.class)
public class KafkaProducerAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ProducerFactory<String, byte[]> kafkaProducerFactory(KafkaClusterProperties properties) {
        Map<String, Object> config = new HashMap<>();
        applyBootstrapServers(config, properties.getBootstrapServers());
        ProducerProperties producer = properties.getProducer();
        config.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        config.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
        config.put(ProducerConfig.ACKS_CONFIG, producer.getAcks());
        config.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, producer.isIdempotence());
        config.put(ProducerConfig.LINGER_MS_CONFIG, toMillis(producer.getLinger()));
        config.put(ProducerConfig.BATCH_SIZE_CONFIG, producer.getBatchSize());
        config.put(ProducerConfig.RETRIES_CONFIG, producer.getRetries());
        config.put(ProducerConfig.CLIENT_ID_CONFIG, properties.getClientIdPrefix() + "-producer");

        applySecurity(config, properties.getSecurity());

        DefaultKafkaProducerFactory<String, byte[]> factory = new DefaultKafkaProducerFactory<>(config);
        if (producer.isTransactional()) {
            factory.setTransactionIdPrefix(producer.getTransactionalIdPrefix());
        }
        return factory;
    }

    @Bean
    @ConditionalOnMissingBean
    public KafkaTemplate<String, byte[]> kafkaTemplate(ProducerFactory<String, byte[]> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    @ConditionalOnMissingBean
    public ProtobufEventMapper protobufEventMapper() {
        return new ProtobufEventMapper();
    }

    @Bean
    @ConditionalOnMissingBean
    public ProtobufEnvelopeMapper protobufEnvelopeMapper(ProtobufEventMapper eventMapper) {
        return new ProtobufEnvelopeMapper(eventMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnProperty(prefix = "zero.kafka.producer", name = "enabled", havingValue = "true", matchIfMissing = true)
    public KafkaEventPublisher kafkaEventPublisher(KafkaTemplate<String, byte[]> kafkaTemplate,
                                                   ProtobufEnvelopeMapper envelopeMapper) {
        return new KafkaEventPublisher(kafkaTemplate, envelopeMapper);
    }

    private static long toMillis(Duration duration) {
        return duration != null ? duration.toMillis() : 0L;
    }

    private static void applyBootstrapServers(Map<String, Object> config, List<String> bootstrapServers) {
        if (bootstrapServers == null || bootstrapServers.isEmpty()) {
            throw new IllegalStateException("At least one Kafka bootstrap server must be configured via zero.kafka.bootstrap-servers");
        }
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, String.join(",", bootstrapServers));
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
}
