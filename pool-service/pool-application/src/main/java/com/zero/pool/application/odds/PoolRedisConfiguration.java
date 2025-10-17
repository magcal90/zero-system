package com.zero.pool.application.odds;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.pool.domain.application.service.PoolOddsView;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@ConditionalOnClass(RedisConnectionFactory.class)
class PoolRedisConfiguration {

    @Bean
    RedisTemplate<String, PoolOddsView> poolOddsRedisTemplate(RedisConnectionFactory connectionFactory,
                                                              ObjectMapper objectMapper) {
        RedisTemplate<String, PoolOddsView> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        Jackson2JsonRedisSerializer<PoolOddsView> valueSerializer = new Jackson2JsonRedisSerializer<>(PoolOddsView.class);
        valueSerializer.setObjectMapper(objectMapper);
        template.setValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }
}
