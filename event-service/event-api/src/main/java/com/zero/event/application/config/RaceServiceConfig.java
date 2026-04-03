package com.zero.event.application.config;

import com.zero.event.application.port.output.RaceEventPublisher;
import com.zero.event.application.service.RaceLifecycleService;
import com.zero.event.domain.spi.RaceRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RaceServiceConfig {

    @Bean
    public RaceLifecycleService raceLifecycleService(RaceRepository raceRepository,
                                                     RaceEventPublisher raceEventPublisher) {
        return new RaceLifecycleService(raceRepository, raceEventPublisher);
    }
}
