package com.zero.platform.kafka.autoconfigure;

import com.zero.platform.kafka.logging.KafkaMdcRecordInterceptor;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.AbstractKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.RecordInterceptor;

import java.util.HashMap;
import java.util.Map;
import tools.jackson.databind.ObjectMapper;

@AutoConfiguration
@ConditionalOnClass({ProducerFactory.class, ConsumerFactory.class})
public class ZeroKafkaAutoConfiguration {

    @Bean
    public RecordInterceptor<Object, Object> zeroKafkaMdcRecordInterceptor(ObjectProvider<ObjectMapper> objectMapperProvider,
                                                                            ObjectProvider<MeterRegistry> meterRegistryProvider) {
        ObjectMapper objectMapper = objectMapperProvider.getIfAvailable(ObjectMapper::new);
        return new KafkaMdcRecordInterceptor(objectMapper, meterRegistryProvider.getIfAvailable());
    }

    @Bean
    public static BeanPostProcessor zeroKafkaFactoryDefaultsPostProcessor(
            ObjectProvider<RecordInterceptor<Object, Object>> zeroKafkaMdcRecordInterceptorProvider) {
        return new BeanPostProcessor() {
            @Override
            @SuppressWarnings("NullableProblems")
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof DefaultKafkaProducerFactory<?, ?> producerFactory) {
                    Map<String, Object> defaults = new HashMap<>();
                    defaults.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
                    defaults.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
                    defaults.put(ProducerConfig.ACKS_CONFIG, "all");
                    defaults.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
                    defaults.put(ProducerConfig.RETRIES_CONFIG, 3);
                    defaults.put(ProducerConfig.LINGER_MS_CONFIG, 5);
                    defaults.put(ProducerConfig.BATCH_SIZE_CONFIG, 16384);
                    producerFactory.updateConfigs(putIfMissing(producerFactory.getConfigurationProperties(), defaults));
                }
                if (bean instanceof DefaultKafkaConsumerFactory<?, ?> consumerFactory) {
                    Map<String, Object> defaults = new HashMap<>();
                    defaults.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
                    defaults.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
                    defaults.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
                    defaults.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
                    consumerFactory.updateConfigs(putIfMissing(consumerFactory.getConfigurationProperties(), defaults));
                }
                if (bean instanceof AbstractKafkaListenerContainerFactory<?, ?, ?> listenerFactory
                        && listenerFactory.getRecordInterceptor() == null) {
                    RecordInterceptor<Object, Object> zeroKafkaMdcRecordInterceptor =
                            zeroKafkaMdcRecordInterceptorProvider.getIfAvailable();
                    if (zeroKafkaMdcRecordInterceptor == null) {
                        return bean;
                    }
                    @SuppressWarnings({"rawtypes", "unchecked"})
                    RecordInterceptor rawInterceptor = zeroKafkaMdcRecordInterceptor;
                    listenerFactory.setRecordInterceptor(rawInterceptor);
                }
                return bean;
            }
        };
    }

    private static Map<String, Object> putIfMissing(Map<String, Object> existing, Map<String, Object> defaults) {
        Map<String, Object> merged = new HashMap<>(defaults);
        merged.putAll(existing);
        return merged;
    }
}
