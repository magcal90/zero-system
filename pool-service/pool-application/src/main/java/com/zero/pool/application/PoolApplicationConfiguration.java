package com.zero.pool.application;

import com.zero.pool.domain.application.service.PoolEventGateway;
import com.zero.pool.domain.application.service.PoolRecordingService;
import com.zero.pool.domain.application.service.PoolRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PoolApplicationConfiguration {

    @Bean
    PoolRecordingService poolRecordingService(PoolRepository poolRepository,
                                              PoolEventGateway poolEventGateway) {
        return new PoolRecordingService(poolRepository, poolEventGateway);
    }
}
