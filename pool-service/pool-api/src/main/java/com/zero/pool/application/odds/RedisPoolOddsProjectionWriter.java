package com.zero.pool.application.odds;

import com.zero.pool.domain.application.service.PoolOddsProjectionWriter;
import com.zero.pool.domain.application.service.PoolOddsView;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("redisPoolOddsProjectionWriter")
@ConditionalOnBean(RedisTemplate.class)
@org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean(PoolOddsProjectionWriter.class)
public class RedisPoolOddsProjectionWriter implements PoolOddsProjectionWriter {

    private final RedisTemplate<String, PoolOddsView> redisTemplate;

    public RedisPoolOddsProjectionWriter(RedisTemplate<String, PoolOddsView> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void write(PoolOddsView view) {
        redisTemplate.opsForValue().set(redisKey(view.poolId()), view);
    }

    @Override
    public Optional<PoolOddsView> find(String poolId) {
        PoolOddsView value = redisTemplate.opsForValue().get(redisKey(poolId));
        return Optional.ofNullable(value);
    }

    private String redisKey(String poolId) {
        return "pool:odds:" + poolId;
    }
}
