package com.zero.settlement.application;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.settlement.domain.core.resulting.DividendCalculator;
import com.zero.settlement.domain.application.service.DividendDeclarationService;
import com.zero.settlement.domain.application.service.DividendQueryService;
import com.zero.settlement.domain.application.service.DividendRepository;
import com.zero.settlement.domain.application.service.ResultingCoordinationService;
import com.zero.settlement.domain.application.service.ResultingDeclarationService;
import com.zero.settlement.domain.application.service.ResultingInputRepository;
import com.zero.settlement.domain.application.service.SettlementEventGateway;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import com.zero.settlement.domain.application.service.SettlementRepository;
import com.zero.settlement.domain.application.service.WalletSettlementGateway;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardInstructionRepository;
import com.zero.settlement.domain.core.PlaceForecastDeadHeatTable;
import com.zero.settlement.domain.core.SettlementCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
public class SettlementApplicationConfiguration {

    @Bean
    SettlementProcessingService settlementProcessingService(SettlementRepository repository,
                                                            SettlementEventGateway eventGateway,
                                                            WalletSettlementGateway walletSettlementGateway,
                                                            @Value("${zero.settlement.minimum-dividend.enabled:true}") boolean minimumDividendEnabled,
                                                            @Value("${zero.settlement.minimum-dividend.amount:1.00}") BigDecimal minimumDividendAmount) {
        SettlementCalculator calculator = minimumDividendEnabled
                ? new SettlementCalculator(minimumDividendAmount)
                : new SettlementCalculator();
        return new SettlementProcessingService(
                repository,
                eventGateway,
                walletSettlementGateway,
                calculator,
                PlaceForecastDeadHeatTable.loadDefault(),
                Clock.systemUTC()
        );
    }

    @Bean
    DividendDeclarationService dividendDeclarationService(DividendRepository repository,
                                                          SettlementEventGateway eventGateway) {
        return new DividendDeclarationService(repository, eventGateway, Clock.systemUTC());
    }

    @Bean
    DividendQueryService dividendQueryService(DividendRepository repository,
                                              ResultingInputRepository resultingInputRepository,
                                              CarryForwardInstructionRepository carryForwardInstructionRepository) {
        return new DividendQueryService(repository, resultingInputRepository, carryForwardInstructionRepository);
    }

    @Bean
    ResultingDeclarationService resultingDeclarationService(DividendDeclarationService dividendDeclarationService,
                                                            @Value("${zero.settlement.resulting.publisher-enabled:false}") boolean publisherEnabled,
                                                            @Value("${zero.settlement.minimum-dividend.enabled:true}") boolean minimumDividendEnabled,
                                                            @Value("${zero.settlement.minimum-dividend.amount:1.00}") BigDecimal minimumDividendAmount,
                                                            @Value("${zero.settlement.minimum-dividend.pool-types:WIN}") String minimumPoolTypes) {
        DividendCalculator.MinimumDividendPolicy policy = minimumDividendEnabled
                ? new DividendCalculator.MinimumDividendPolicy(minimumDividendAmount, parsePoolTypes(minimumPoolTypes))
                : DividendCalculator.MinimumDividendPolicy.disabled();
        return new ResultingDeclarationService(
                new DividendCalculator(policy),
                dividendDeclarationService,
                Clock.systemUTC(),
                publisherEnabled
        );
    }

    @Bean
    ResultingCoordinationService resultingCoordinationService(ResultingInputRepository inputRepository,
                                                              ResultingDeclarationService declarationService) {
        return new ResultingCoordinationService(inputRepository, declarationService);
    }

    private Set<BetPoolType> parsePoolTypes(String configuredTypes) {
        if (configuredTypes == null || configuredTypes.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(configuredTypes.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(BetPoolType::valueOf)
                .collect(Collectors.toUnmodifiableSet());
    }
}
