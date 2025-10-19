package com.zero.wallet.messaging;

import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.wallet.domain.application.service.RefundWalletCommand;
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

class WalletRefundRequestedConsumerTest {

    private RecordingWalletApplicationService walletApplicationService;
    private WalletRefundRequestedConsumer consumer;
    private RecordingDeadLetterPublisher deadLetterPublisher;

    @BeforeEach
    void setUp() {
        walletApplicationService = new RecordingWalletApplicationService();
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        PayloadValidator payloadValidator = new PayloadValidator(resolver) {
            @Override
            public void validate(String schemaReference, Object payload) {
                // skip schema validation in unit test
            }
        };
        deadLetterPublisher = new RecordingDeadLetterPublisher();
        consumer = new WalletRefundRequestedConsumer(walletApplicationService, new EnvelopeValidator(), payloadValidator, deadLetterPublisher);
    }

    @Test
    void convertsEnvelopeIntoRefundCommand() {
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

        consumer.onMessage(envelope);

        assertThat(walletApplicationService.lastCommand).isNotNull();
        assertThat(walletApplicationService.lastCommand.walletId()).isEqualTo("wallet-77");
        assertThat(walletApplicationService.lastCommand.referenceId()).isEqualTo("bet-77");
    }

    private static final class RecordingWalletApplicationService extends WalletApplicationService {

        private RefundWalletCommand lastCommand;

        private RecordingWalletApplicationService() {
            super(new NoopWalletRepository(), new NoopWalletEventGateway());
        }

        @Override
        public WalletOperationResult refund(RefundWalletCommand command) {
            this.lastCommand = command;
            return new WalletOperationResult(command.walletId(), command.amount(), command.correlationId());
        }
    }

    private static final class NoopWalletRepository implements WalletRepository {

        @Override
        public java.util.Optional<com.zero.wallet.domain.core.Wallet> findByWalletId(String walletId) {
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

        @Override
        public void publish(EventEnvelope<?> envelope, String errorReason, String idempotencyKey, Throwable cause) {
            // no-op for this test
        }
    }
}
