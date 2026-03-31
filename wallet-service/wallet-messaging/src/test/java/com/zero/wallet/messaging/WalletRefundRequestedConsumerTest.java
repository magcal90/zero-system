package com.zero.wallet.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.wallet.domain.application.service.RefundWalletCommand;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import com.zero.wallet.domain.application.service.WalletOperationResult;
import com.zero.wallet.domain.application.service.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WalletRefundRequestedConsumerTest {

    private RecordingWalletApplicationService walletApplicationService;
    private WalletRefundRequestedConsumer consumer;
    private RecordingDeadLetterPublisher deadLetterPublisher;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        walletApplicationService = new RecordingWalletApplicationService();
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // skip schema validation in unit test
            }
        };
        deadLetterPublisher = new RecordingDeadLetterPublisher();
        consumer = new WalletRefundRequestedConsumer(
                walletApplicationService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator,
                deadLetterPublisher
        );
    }

    @Test
    void convertsEnvelopeIntoRefundCommand() throws Exception {
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                "req-77",
                "wallet-77",
                "acct-77",
                BigDecimal.valueOf(10.50),
                "HKD",
                "bet-77",
                "SETTLEMENT_REFUND",
                Instant.parse("2025-01-09T02:00:00Z"),
                "corr-77"
        );
        EventEnvelope<WalletRefundRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.refund.requested.v1",
                "v1",
                Instant.now(),
                "corr-77",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(walletApplicationService.lastCommand).isNotNull();
        assertThat(walletApplicationService.lastCommand.walletId()).isEqualTo("wallet-77");
        assertThat(walletApplicationService.lastCommand.referenceId()).isEqualTo("bet-77");
    }

    @Test
    void acceptsHyphenatedWalletRefundRequestedEventType() throws Exception {
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                "req-78",
                "wallet-78",
                "acct-78",
                BigDecimal.valueOf(7.25),
                "HKD",
                "bet-78",
                "SETTLEMENT_REFUND",
                Instant.parse("2025-01-10T02:00:00Z"),
                "corr-78"
        );
        EventEnvelope<WalletRefundRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.refund-requested.v1",
                "v1",
                Instant.now(),
                "corr-78",
                "wagering-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(walletApplicationService.lastCommand).isNotNull();
        assertThat(walletApplicationService.lastCommand.walletId()).isEqualTo("wallet-78");
    }

    @Test
    void routesUnexpectedRefundErrorsToDeadLetterWithRequestId() throws Exception {
        walletApplicationService.throwSystemError = true;
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                "req-79",
                "wallet-79",
                "acct-79",
                BigDecimal.valueOf(4.00),
                "HKD",
                "bet-79",
                "SETTLEMENT_REFUND",
                Instant.parse("2025-01-10T03:00:00Z"),
                "corr-79"
        );
        EventEnvelope<WalletRefundRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.refund.requested.v1",
                "v1",
                Instant.now(),
                "corr-79",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(deadLetterPublisher.published).isTrue();
        assertThat(deadLetterPublisher.lastEnvelope.eventType()).isEqualTo(envelope.eventType());
        assertThat(deadLetterPublisher.lastEnvelope.correlationId()).isEqualTo(envelope.correlationId());
        assertThat(deadLetterPublisher.lastEnvelope.payload()).isInstanceOf(WalletRefundRequestedData.class);
        assertThat(((WalletRefundRequestedData) deadLetterPublisher.lastEnvelope.payload()).requestId()).isEqualTo("req-79");
        assertThat(deadLetterPublisher.lastIdempotencyKey).isEqualTo("req-79");
    }

    @Test
    void rejectsBlankEnvelopeCorrelationIdPerCanonicalEnvelopeRules() throws Exception {
        WalletRefundRequestedData payload = new WalletRefundRequestedData(
                "req-80",
                "wallet-80",
                "acct-80",
                BigDecimal.valueOf(1.00),
                "HKD",
                "bet-80",
                "SETTLEMENT_REFUND",
                Instant.parse("2025-01-10T04:00:00Z"),
                "corr-80"
        );
        EventEnvelope<WalletRefundRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.refund.requested.v1",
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

    private static final class RecordingWalletApplicationService extends WalletApplicationService {

        private RefundWalletCommand lastCommand;
        private boolean throwSystemError;

        private RecordingWalletApplicationService() {
            super(new NoopWalletRepository(), new NoopWalletEventGateway());
        }

        @Override
        public WalletOperationResult refund(RefundWalletCommand command) {
            this.lastCommand = command;
            if (throwSystemError) {
                throw new RuntimeException("refund failure");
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
