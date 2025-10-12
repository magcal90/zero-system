package com.zero.wallet.application.web;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.dataaccess.outbox.OutboxMessageRepository;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import com.zero.wallet.domain.core.WalletTransactionType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class WalletRestIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private RecordingKafkaEventPublisher recordingKafkaEventPublisher;

    @Autowired
    private OutboxMessageRepository outboxMessageRepository;

    @Test
    void debitEndpointUpdatesWalletAndPublishesEvent() throws Exception {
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

        mockMvc.perform(post("/api/v1/wallets/{walletId}/debits", "wallet-integration")
                        .header("X-Account-Id", "account-integration")
                        .header("X-Correlation-Id", "corr-123")
                        .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "amount": 15.50,
                          "referenceId": "bet-789",
                          "reason": "Bet placement",
                          "currency": "HKD"
                        }
                        """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.walletId").value("wallet-integration"))
                .andExpect(jsonPath("$.correlationId").value("corr-123"))
                .andExpect(jsonPath("$.balance").value(84.5));

        Wallet updated = walletRepository.findByWalletId("wallet-integration").orElseThrow();
        assertThat(updated.balance()).isEqualByComparingTo(new BigDecimal("84.50"));
        assertThat(updated.transactions()).hasSize(2);
        assertThat(updated.transactions().get(1).type()).isEqualTo(WalletTransactionType.DEBIT);

        assertThat(recordingKafkaEventPublisher.topics())
                .contains(KafkaTopics.WALLET_EVENTS);
        assertThat(recordingKafkaEventPublisher.envelopes()).isNotEmpty();
        assertThat(outboxMessageRepository.findAll()).isNotEmpty();
    }

    @Test
    void getEndpointRejectsMismatchedAccount() throws Exception {
        Wallet wallet = Wallet.restore(
                "wallet-mismatch",
                "account-expected",
                "HKD",
                new BigDecimal("50.00"),
                List.of()
        );
        walletRepository.save(wallet);

        mockMvc.perform(get("/api/v1/wallets/{walletId}", "wallet-mismatch")
                        .header("X-Account-Id", "account-other"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("WALLET_ACCOUNT_MISMATCH"));
    }

    @TestConfiguration
    static class WalletTestConfig {

        @Bean
        @Primary
        RecordingKafkaEventPublisher recordingKafkaEventPublisher() {
            return new RecordingKafkaEventPublisher();
        }
    }

    static class RecordingKafkaEventPublisher extends KafkaEventPublisher {

        private final List<String> topics = new ArrayList<>();
        private final List<EventEnvelope<?>> envelopes = new ArrayList<>();

        RecordingKafkaEventPublisher() {
            super(null, null);
        }

        @Override
        public <T> void publish(String topic, EventEnvelope<T> envelope) {
            topics.add(topic);
            envelopes.add(envelope);
        }

        List<String> topics() {
            return List.copyOf(topics);
        }

        List<EventEnvelope<?>> envelopes() {
            return List.copyOf(envelopes);
        }
    }
}
