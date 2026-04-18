package com.zero.event.application;

import com.zero.event.application.port.output.RaceEventPublisher;
import com.zero.event.application.service.RaceLifecycleService;
import com.zero.event.domain.spi.RaceRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EventApplicationConfiguration {

    // Wiring is resolved in event-boot composition where adapter modules are present:
    // - RaceRepository from event-persistence-adapter
    // - RaceEventPublisher from event-messaging-adapter
    @Bean
    RaceLifecycleService raceLifecycleService(RaceRepository raceRepository,
                                              RaceEventPublisher raceEventPublisher) {
        return new RaceLifecycleService(raceRepository, raceEventPublisher);
    }
}
