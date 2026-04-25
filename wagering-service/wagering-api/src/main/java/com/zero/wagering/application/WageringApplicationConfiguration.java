package com.zero.wagering.application;

import com.zero.common.domain.BetTypeRegistry;
import com.zero.common.domain.YamlBetTypeRegistry;
import com.zero.wagering.domain.application.service.BetCombinationCalculator;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.OpaqueIdGenerator;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.PoolAvailabilityService;
import com.zero.wagering.domain.application.service.IdempotencyRecordRepository;
import com.zero.wagering.domain.application.service.RollBetReinvestmentService;
import com.zero.wagering.domain.application.service.StalePoolRequestedSagaReconciliationService;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.DefaultBetPlacementService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.time.Clock;
import java.util.function.Supplier;

@Configuration
public class WageringApplicationConfiguration {

    @Bean
    public Clock wageringClock() {
        return Clock.systemUTC();
    }

    @Bean
    public BetTypeRegistry betTypeRegistry() {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();
        try {
            registry.load("/bet-rules.yaml");
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load bet rules", e);
        }
        return registry;
    }

    @Bean
    public Supplier<String> wageringIdGenerator(@Value("${wagering.id-generation.strategy:UUID}") String idGenerationStrategy,
                                                Clock wageringClock) {
        return OpaqueIdGenerator.fromStrategy(idGenerationStrategy, wageringClock);
    }

    @Bean
    public BetPlacementService betPlacementService(Clock wageringClock,
                                                   BetTypeRegistry betTypeRegistry,
                                                   Supplier<String> wageringIdGenerator) {
        return new DefaultBetPlacementService(betTypeRegistry, wageringClock, wageringIdGenerator);
    }

    @Bean
    public BetCombinationCalculator betCombinationCalculator() {
        return new BetCombinationCalculator();
    }

    @Bean
    public RollBetReinvestmentService rollBetReinvestmentService(WageringEventGateway eventGateway,
                                                                 Clock wageringClock) {
        return new RollBetReinvestmentService(eventGateway, wageringClock);
    }

    @Bean
    public PlaceBetApplicationService placeBetApplicationService(BetPlacementService betPlacementService,
                                                                 TicketRepository ticketRepository,
                                                                 BetPlacementSagaRepository sagaRepository,
                                                                 WageringEventGateway eventGateway,
                                                                 PoolAvailabilityService poolAvailabilityService,
                                                                 IdempotencyRecordRepository idempotencyRecordRepository,
                                                                 BetTypeRegistry betTypeRegistry,
                                                                 BetCombinationCalculator betCombinationCalculator,
                                                                 Clock wageringClock,
                                                                 @Value("${wagering.idempotency.ttl:PT10M}") java.time.Duration idempotencyTtl,
                                                                 Supplier<String> wageringIdGenerator) {
        return new PlaceBetApplicationService(
                betPlacementService,
                ticketRepository,
                sagaRepository,
                eventGateway,
                poolAvailabilityService,
                wageringClock,
                idempotencyRecordRepository,
                idempotencyTtl,
                wageringIdGenerator,
                betTypeRegistry,
                betCombinationCalculator
        );
    }

    @Bean
    public StalePoolRequestedSagaReconciliationService stalePoolRequestedSagaReconciliationService(
            BetPlacementSagaRepository sagaRepository,
            TicketRepository ticketRepository,
            PlaceBetApplicationService placeBetApplicationService,
            Clock wageringClock) {
        return new StalePoolRequestedSagaReconciliationService(
                sagaRepository,
                ticketRepository,
                placeBetApplicationService,
                wageringClock
        );
    }
}
