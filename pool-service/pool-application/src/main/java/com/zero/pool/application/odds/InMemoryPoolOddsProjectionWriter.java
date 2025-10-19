package com.zero.pool.application.odds;

import com.zero.pool.domain.application.service.PoolOddsProjectionWriter;
import com.zero.pool.domain.application.service.PoolOddsView;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
@ConditionalOnMissingBean(name = "redisPoolOddsProjectionWriter")
public class InMemoryPoolOddsProjectionWriter implements PoolOddsProjectionWriter {

    private final Map<String, PoolOddsView> storage = new ConcurrentHashMap<>();

    @Override
    public void write(PoolOddsView view) {
        storage.put(view.poolId(), view);
    }

    @Override
    public Optional<PoolOddsView> find(String poolId) {
        return Optional.ofNullable(storage.get(poolId));
    }
}
