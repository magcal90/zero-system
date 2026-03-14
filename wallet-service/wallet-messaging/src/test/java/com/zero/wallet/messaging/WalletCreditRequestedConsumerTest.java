package com.zero.wallet.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.wallet.domain.application.service.CreditWalletCommand;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import com.zero.wallet.domain.application.service.WalletOperationResult;
import com.zero.wallet.domain.application.service.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WalletCreditRequestedConsumerTest {

    private RecordingWalletApplicationService walletApplicationService;
    private WalletCreditRequestedConsumer consumer;
    private RecordingDeadLetterPublisher deadLetterPublisher;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        walletApplicationService = new RecordingWalletApplicationService();
        objectMapper = new ObjectMapper().findAndRegisterModules();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // no-op for unit test
            }
        };
        deadLetterPublisher = new RecordingDeadLetterPublisher();
        consumer = new WalletCreditRequestedConsumer(
                walletApplicationService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator,
                deadLetterPublisher
        );
    }

    @Test
    void convertsEnvelopeIntoCreditCommand() throws Exception {
        WalletCreditRequestedData payload = new WalletCreditRequestedData(
                "req-99",
                "wallet-99",
                "acct-99",
                BigDecimal.valueOf(64.25),
                "HKD",
                "bet-99",
                "SETTLEMENT_PAYOUT",
                Instant.parse("2025-01-09T00:00:00Z"),
                "corr-99"
        );
        EventEnvelope<WalletCreditRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.credit.requested.v1",
                "v1",
                Instant.now(),
                "corr-99",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(walletApplicationService.lastCommand).isNotNull();
        assertThat(walletApplicationService.lastCommand.walletId()).isEqualTo("wallet-99");
        assertThat(walletApplicationService.lastCommand.reason()).isEqualTo("SETTLEMENT_PAYOUT");
        assertThat(walletApplicationService.lastCommand.referenceId()).isEqualTo("bet-99");
    }

    @Test
    void acceptsHyphenatedWalletCreditRequestedEventType() throws Exception {
        WalletCreditRequestedData payload = new WalletCreditRequestedData(
                "req-101",
                "wallet-101",
                "acct-101",
                BigDecimal.valueOf(10),
                "HKD",
                "bet-101",
                "SETTLEMENT_PAYOUT",
                Instant.parse("2025-01-11T00:00:00Z"),
                "corr-101"
        );
        EventEnvelope<WalletCreditRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.credit-requested.v1",
                "v1",
                Instant.now(),
                "corr-101",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(walletApplicationService.lastCommand).isNotNull();
        assertThat(walletApplicationService.lastCommand.walletId()).isEqualTo("wallet-101");
    }

    @Test
    void routesUnexpectedCreditErrorsToDeadLetter() throws Exception {
        walletApplicationService.throwSystemError = true;
        WalletCreditRequestedData payload = new WalletCreditRequestedData(
                "req-100",
                "wallet-100",
                "acct-100",
                BigDecimal.valueOf(12.34),
                "HKD",
                "bet-100",
                "SETTLEMENT_PAYOUT",
                Instant.parse("2025-01-10T00:00:00Z"),
                "corr-100"
        );
        EventEnvelope<WalletCreditRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.credit.requested.v1",
                "v1",
                Instant.now(),
                "corr-100",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(deadLetterPublisher.published).isTrue();
        assertThat(deadLetterPublisher.lastEnvelope.eventType()).isEqualTo(envelope.eventType());
        assertThat(deadLetterPublisher.lastEnvelope.correlationId()).isEqualTo(envelope.correlationId());
        assertThat(deadLetterPublisher.lastEnvelope.payload()).isInstanceOf(WalletCreditRequestedData.class);
        assertThat(((WalletCreditRequestedData) deadLetterPublisher.lastEnvelope.payload()).requestId()).isEqualTo("req-100");
        assertThat(deadLetterPublisher.lastIdempotencyKey).isEqualTo("req-100");
    }

    @Test
    void rejectsBlankEnvelopeCorrelationIdPerCanonicalEnvelopeRules() throws Exception {
        WalletCreditRequestedData payload = new WalletCreditRequestedData(
                "req-102",
                "wallet-102",
                "acct-102",
                BigDecimal.valueOf(2),
                "HKD",
                "bet-102",
                "SETTLEMENT_PAYOUT",
                Instant.parse("2025-01-12T00:00:00Z"),
                "corr-102"
        );
        EventEnvelope<WalletCreditRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.credit.requested.v1",
                "v1",
                Instant.now(),
                "",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(deadLetterPublisher.published).isFalse();
        assertThat(walletApplicationService.lastCommand).isNull();
    }

    @Test
    void consumesDebeziumJsonWalletCreditRequest() throws Exception {
        byte[] payload = ("""
                {
                  "schema": {"type":"struct"},
                  "payload": {
                    "eventType": "account.wallet.credit.requested.v1",
                    "eventVersion": "v1",
                    "occurredAt": "2025-01-12T00:00:00Z",
                    "source": "settlement-service",
                    "payload": {
                      "requestId": "req-json-1",
                      "walletId": "wallet-json-1",
                      "accountId": "acct-json-1",
                      "amount": 8.0,
                      "currency": "HKD",
                      "referenceId": "bet-json-1",
                      "reason": "SETTLEMENT_PAYOUT",
                      "requestedAt": "2025-01-12T00:00:00Z",
                      "correlationId": "corr-json-1"
                    },
                    "correlationId": "corr-json-1",
                    "producedAt": "2025-01-12T00:00:01Z",
                    "partitionKey": "wallet-json-1",
                    "metadata": {}
                  }
                }
                """).getBytes(java.nio.charset.StandardCharsets.UTF_8);

        consumer.onMessage(payload);

        assertThat(walletApplicationService.lastCommand).isNotNull();
        assertThat(walletApplicationService.lastCommand.walletId()).isEqualTo("wallet-json-1");
        assertThat(walletApplicationService.lastCommand.amount()).isEqualByComparingTo("8.0");
        assertThat(walletApplicationService.lastCommand.referenceId()).isEqualTo("bet-json-1");
    }

    private static final class RecordingWalletApplicationService extends WalletApplicationService {

        private CreditWalletCommand lastCommand;
        private boolean throwSystemError;

        private RecordingWalletApplicationService() {
            super(new NoopWalletRepository(), new NoopWalletEventGateway());
        }

        @Override
        public WalletOperationResult credit(CreditWalletCommand command) {
            this.lastCommand = command;
            if (throwSystemError) {
                throw new RuntimeException("credit failure");
            }
            return new WalletOperationResult(command.walletId(), command.amount(), command.correlationId());
        }
    }

    private static final class NoopWalletRepository implements WalletRepository {

        @Override
        public java.util.Optional<com.zero.wallet.domain.core.Wallet> findByWalletId(String walletId) {
            return java.util.Optional.empty();
        }

        @Override
        public java.util.Optional<com.zero.wallet.domain.core.Wallet> findByAccountId(String accountId) {
            return java.util.Optional.empty();
        }

        @Override
        public void save(com.zero.wallet.domain.core.Wallet wallet) {
            // no-op
        }
    }

    private static final class NoopWalletEventGateway implements WalletEventGateway {

        @Override
        public void publishWalletDebited(EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitedData> envelope) {
        }

        @Override
        public void publishWalletCredited(EventEnvelope<com.zero.common.domain.events.wallet.WalletCreditedData> envelope) {
        }

        @Override
        public void publishWalletRefunded(EventEnvelope<com.zero.common.domain.events.wallet.WalletRefundedData> envelope) {
        }

        @Override
        public void publishWalletDebitFailed(EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitFailedData> envelope) {
        }
    }

    private static final class RecordingDeadLetterPublisher implements WalletCommandDeadLetterPublisher {

        private boolean published;
        private EventEnvelope<?> lastEnvelope;
        private String lastIdempotencyKey;

        @Override
        public void publish(EventEnvelope<?> envelope, String errorReason, String idempotencyKey, Throwable cause) {
            this.published = true;
            this.lastEnvelope = envelope;
            this.lastIdempotencyKey = idempotencyKey;
        }
    }
}
