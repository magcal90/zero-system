package com.zero.settlement.application;

import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.settlement.boot.SettlementBootApplication;
import com.zero.settlement.dataaccess.OutboxEventEntity;
import com.zero.settlement.dataaccess.OutboxEventRepository;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = SettlementBootApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "spring.cloud.bus.enabled=false",
                "spring.cloud.discovery.enabled=false"
        }
)
@ActiveProfiles("test")
@Import(SettlementOutboxIntegrationTest.SchemaValidatorTestConfiguration.class)
@Transactional
class SettlementOutboxIntegrationTest {

    @Autowired
    private SettlementProcessingService settlementProcessingService;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Test
    void settleWritesOutboxRowsForSettlementAndWalletEvents() {
        settlementProcessingService.recordRegisteredBet(new BetRegisteredData(
                "bet-it-1",
                "ticket-it-1",
                "pool-it-1",
                "account-it-1",
                new BigDecimal("10.00"),
                1,
                new BigDecimal("100.00"),
                new BigDecimal("50.00"),
                "HKD",
                Instant.parse("2025-01-01T00:00:00Z")
        ));

        settlementProcessingService.settle(new DividendDeclaredData(
                "pool-it-1",
                "race-it-1",
                Instant.parse("2025-01-01T00:05:00Z"),
                Map.of(1, new BigDecimal("8.84")),
                "v1",
                "HALF_UP",
                "HKD",
                BigDecimal.ZERO,
                false,
                1,
                1,
                0
        ));

        assertThat(outboxEventRepository.findAll())
                .isNotEmpty()
                .anySatisfy(event -> {
                    assertThat(event.getTopic()).isNotBlank();
                    assertThat(event.getEventType()).isNotBlank();
                    assertThat(event.getPayload()).isNotBlank();
                    assertThat(event.getCreatedAt()).isNotNull();
                });

        OutboxEventEntity settlementEvent = outboxEventRepository.findAll().stream()
                .filter(event -> "betting.bet.settled.v1".equals(event.getEventType()))
                .findFirst()
                .orElseThrow();
        assertThat(settlementEvent.getTopic()).isEqualTo(KafkaTopics.SETTLEMENT_EVENTS);
    }

    @TestConfiguration
    static class SchemaValidatorTestConfiguration {

        @Bean
        EnvelopeValidator envelopeValidator() {
            return new EnvelopeValidator();
        }

        @Bean
        PayloadValidator payloadValidator() {
            return new PayloadValidator();
        }
    }
}
