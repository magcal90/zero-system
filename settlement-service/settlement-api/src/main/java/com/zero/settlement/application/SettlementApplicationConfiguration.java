package com.zero.settlement.application;

import com.zero.settlement.domain.application.service.DividendDeclarationService;
import com.zero.settlement.domain.application.service.DividendRepository;
import com.zero.settlement.domain.application.service.SettlementEventGateway;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import com.zero.settlement.domain.application.service.SettlementRepository;
import com.zero.settlement.domain.application.service.WalletSettlementGateway;
import com.zero.settlement.domain.core.PlaceForecastDeadHeatTable;
import com.zero.settlement.domain.core.SettlementCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.Clock;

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
}
