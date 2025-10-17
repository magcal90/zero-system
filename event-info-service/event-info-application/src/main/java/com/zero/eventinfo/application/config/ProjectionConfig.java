package com.zero.eventinfo.application.config;

import com.zero.eventinfo.application.service.RaceProjectionService;
import com.zero.eventinfo.domain.spi.RaceViewRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProjectionConfig {

    @Bean
    public RaceProjectionService raceProjectionService(RaceViewRepository raceViewRepository) {
        return new RaceProjectionService(raceViewRepository);
    }
}
