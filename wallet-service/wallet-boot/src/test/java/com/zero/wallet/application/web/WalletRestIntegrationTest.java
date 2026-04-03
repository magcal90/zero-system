package com.zero.wallet.application.web;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.dataaccess.outbox.OutboxEventEntity;
import com.zero.common.dataaccess.outbox.OutboxEventRepository;
import com.zero.wallet.boot.WalletBootApplication;
import com.zero.wallet.domain.application.service.DebitWalletCommand;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import com.zero.wallet.domain.core.WalletTransactionType;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        classes = WalletBootApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "spring.cloud.bus.enabled=false",
                "spring.cloud.discovery.enabled=false"
        }
)
@ActiveProfiles("test")
@Import(WalletRestIntegrationTest.SchemaValidatorTestConfiguration.class)
@Transactional
class WalletRestIntegrationTest {

    @Autowired
    private WalletApplicationService walletApplicationService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Test
    void debitEndpointUpdatesWalletAndPersistsOutboxEvent() throws Exception {
        Wallet wallet = Wallet.restore(
                "wallet-integration",
                "account-integration",
                "HKD",
                new BigDecimal("100.00"),
                List.of(
                        WalletTransaction.restore(
                                "txn-0",
                                "seed",
                                WalletTransactionType.CREDIT,
                                new BigDecimal("100.00"),
                                "Initial funding",
                                new BigDecimal("100.00"),
                                Instant.parse("2025-01-01T00:00:00Z")
                        )
                )
        );
        walletRepository.save(wallet);

        walletApplicationService.debit(new DebitWalletCommand(
                "account-integration",
                "wallet-integration",
                new BigDecimal("15.50"),
                "bet-789",
                "Bet placement",
                "HKD",
                "corr-123"
        ));

        Wallet updated = walletRepository.findByWalletId("wallet-integration").orElseThrow();
        assertThat(updated.balance()).isEqualByComparingTo(new BigDecimal("84.50"));
        assertThat(updated.transactions()).hasSize(2);
        assertThat(updated.transactions().get(1).type()).isEqualTo(WalletTransactionType.DEBIT);

        OutboxEventEntity outboxEvent = outboxEventRepository.findTopByOrderByCreatedAtDesc().orElseThrow();
        assertThat(outboxEvent.getTopic()).isEqualTo(KafkaTopics.WALLET_EVENTS);
        assertThat(outboxEvent.getEventType()).isEqualTo("account.wallet.debited.v1");
        assertThat(outboxEvent.getPayload()).isNotBlank();
        assertThat(outboxEvent.getPayload()).contains("\"eventType\":\"account.wallet.debited.v1\"");
        assertThat(outboxEvent.getCreatedAt()).isNotNull();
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
