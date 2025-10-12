package com.zero.dividend.application;

import com.zero.dividend.domain.application.service.DividendCalculationService;
import com.zero.dividend.domain.application.service.DividendEventGateway;
import com.zero.dividend.domain.application.service.DividendRepository;
import com.zero.dividend.domain.core.DividendCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class DividendApplicationConfiguration {

    @Bean
    DividendCalculationService dividendCalculationService(DividendRepository repository,
                                                          DividendEventGateway eventGateway) {
        return new DividendCalculationService(repository, eventGateway, new DividendCalculator(), Clock.systemUTC());
    }
}
