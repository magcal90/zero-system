package com.zero.pool.application.odds;

import com.zero.pool.domain.application.service.PoolOddsView;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@ConditionalOnClass(RedisConnectionFactory.class)
class PoolRedisConfiguration {

    @Bean
    RedisTemplate<String, PoolOddsView> poolOddsRedisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, PoolOddsView> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        JacksonJsonRedisSerializer<PoolOddsView> valueSerializer = new JacksonJsonRedisSerializer<>(PoolOddsView.class);
        template.setValueSerializer(valueSerializer);
        template.afterPropertiesSet();
        return template;
    }
}
