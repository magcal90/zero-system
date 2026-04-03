package com.zero.pool.application;

import com.zero.pool.domain.application.service.PendingBetRepository;
import com.zero.pool.domain.application.service.PoolDefinitionRepository;
import com.zero.pool.domain.application.service.PoolEventGateway;
import com.zero.pool.domain.application.service.PoolLifecycleService;
import com.zero.pool.domain.application.service.PoolManagementService;
import com.zero.pool.domain.application.service.PoolOddsProjectionWriter;
import com.zero.pool.domain.application.service.PoolQueryService;
import com.zero.pool.domain.application.service.PoolRecordingService;
import com.zero.pool.domain.application.service.PoolRegistrationCoordinator;
import com.zero.pool.domain.application.service.PoolRepository;
import com.zero.pool.domain.application.service.PoolReconciliationService;
import com.zero.pool.domain.application.service.PoolReconciliationViewRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class PoolApplicationConfiguration {

    @Bean
    PoolRecordingService poolRecordingService(PoolRepository poolRepository,
                                              PoolEventGateway poolEventGateway) {
        return new PoolRecordingService(poolRepository, poolEventGateway);
    }

    @Bean
    Clock poolClock() {
        return Clock.systemUTC();
    }

    @Bean
    PoolLifecycleService poolLifecycleService(PoolRepository poolRepository,
                                              PoolEventGateway poolEventGateway,
                                              PoolDefinitionRepository definitionRepository) {
        return new PoolLifecycleService(poolRepository, poolEventGateway, definitionRepository);
    }

    @Bean
    PoolManagementService poolManagementService(PoolDefinitionRepository definitionRepository) {
        return new PoolManagementService(definitionRepository);
    }

    @Bean
    PoolRegistrationCoordinator poolRegistrationCoordinator(PoolRecordingService poolRecordingService,
                                                             PoolEventGateway poolEventGateway,
                                                             PoolDefinitionRepository definitionRepository,
                                                             PendingBetRepository pendingBetRepository,
                                                             PoolOddsProjectionWriter projectionWriter) {
        return new PoolRegistrationCoordinator(poolRecordingService, poolEventGateway, definitionRepository, pendingBetRepository, projectionWriter);
    }

    @Bean
    PoolQueryService poolQueryService(PoolDefinitionRepository definitionRepository,
                                       PoolRepository poolRepository,
                                       PoolOddsProjectionWriter projectionWriter) {
        return new PoolQueryService(definitionRepository, poolRepository, projectionWriter);
    }

    @Bean
    PoolReconciliationService poolReconciliationService(PoolReconciliationViewRepository viewRepository) {
        return new PoolReconciliationService(viewRepository);
    }
}
