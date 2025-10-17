package com.zero.wagering.application;

import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringEventGateway;
import com.zero.wagering.domain.core.BetPlacementService;
import com.zero.wagering.domain.core.DefaultBetPlacementService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class WageringApplicationConfiguration {

    @Bean
    public Clock wageringClock() {
        return Clock.systemUTC();
    }

    @Bean
    public BetPlacementService betPlacementService(Clock wageringClock) {
        return new DefaultBetPlacementService(wageringClock);
    }

    @Bean
    public PlaceBetApplicationService placeBetApplicationService(BetPlacementService betPlacementService,
                                                                 TicketRepository ticketRepository,
                                                                 BetPlacementSagaRepository sagaRepository,
                                                                 WageringEventGateway eventGateway,
                                                                 Clock wageringClock) {
        return new PlaceBetApplicationService(
                betPlacementService,
                ticketRepository,
                sagaRepository,
                eventGateway,
                wageringClock
        );
    }
}
