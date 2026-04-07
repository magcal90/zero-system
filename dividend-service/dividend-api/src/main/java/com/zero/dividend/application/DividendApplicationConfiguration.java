package com.zero.dividend.application;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import com.zero.dividend.domain.application.service.DividendEventGateway;
import com.zero.dividend.domain.application.service.DividendQueryService;
import com.zero.dividend.domain.application.service.DividendReadPort;
import com.zero.dividend.domain.application.service.DividendRepository;
import com.zero.dividend.domain.core.DividendCalculator;
import com.zero.dividend.domain.core.DividendCalculator.MinimumDividendPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
public class DividendApplicationConfiguration {

    @Bean
    DividendCalculationService dividendCalculationService(DividendRepository repository,
                                                          DividendEventGateway eventGateway,
                                                          @Value("${zero.dividend.minimum.enabled:true}") boolean minimumEnabled,
                                                          @Value("${zero.dividend.minimum.amount:1.00}") BigDecimal minimumAmount,
                                                          @Value("${zero.dividend.minimum.pool-types:WIN,PLACE,FORECAST,PLACE_FORECAST,TIERCE,TRIO,QUARTET}") String minimumPoolTypes) {
        MinimumDividendPolicy policy = minimumEnabled
                ? new MinimumDividendPolicy(minimumAmount, parsePoolTypes(minimumPoolTypes))
                : MinimumDividendPolicy.disabled();
        return new DividendCalculationService(repository, eventGateway, new DividendCalculator(policy), Clock.systemUTC());
    }

    @Bean
    DividendQueryService dividendQueryService(DividendReadPort readPort) {
        return new DividendQueryService(readPort);
    }

    private Set<BetPoolType> parsePoolTypes(String rawPoolTypes) {
        if (rawPoolTypes == null || rawPoolTypes.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(rawPoolTypes.split(","))
                .map(String::trim)
                .filter(token -> !token.isBlank())
                .map(BetPoolType::valueOf)
                .collect(Collectors.toSet());
    }
}
