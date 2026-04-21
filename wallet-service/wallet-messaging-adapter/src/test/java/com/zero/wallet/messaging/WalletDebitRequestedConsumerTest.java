package com.zero.wallet.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.wallet.domain.application.service.DebitWalletCommand;
import com.zero.wallet.domain.application.service.WalletApplicationService;
import com.zero.wallet.domain.application.service.WalletEventGateway;
import com.zero.wallet.domain.application.service.WalletOperationResult;
import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WalletDebitRequestedConsumerTest {

    private RecordingWalletApplicationService walletApplicationService;
    private RecordingDeadLetterPublisher deadLetterPublisher;
    private WalletDebitRequestedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        walletApplicationService = new RecordingWalletApplicationService();
        deadLetterPublisher = new RecordingDeadLetterPublisher();
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // no-op for unit tests
            }
        };
        consumer = new WalletDebitRequestedConsumer(
                walletApplicationService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator,
                deadLetterPublisher
        );
    }

    @Test
    void convertsEnvelopeIntoDebitCommand() throws Exception {
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                "req-123",
                "wallet-123",
                "acct-123",
                BigDecimal.valueOf(45.67),
                "HKD",
                "bet-123",
                "BET_STAKE",
                Instant.parse("2025-01-01T10:15:30Z"),
                "corr-123"
        );
        EventEnvelope<WalletDebitRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.debit-requested.v1",
                "v1",
                Instant.now(),
                "corr-123",
                "wagering-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(walletApplicationService.lastCommand).isNotNull();
        assertThat(walletApplicationService.lastCommand.walletId()).isEqualTo("wallet-123");
        assertThat(walletApplicationService.lastCommand.reason()).isEqualTo("BET_STAKE");
        assertThat(walletApplicationService.lastCommand.referenceId()).isEqualTo("bet-123");
    }

    @Test
    void ignoresKnownValidationFailures() throws Exception {
        walletApplicationService.throwInsufficientFunds = true;
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                "req-999",
                "wallet-999",
                "acct-999",
                BigDecimal.TEN,
                "HKD",
                "bet-999",
                "BET_STAKE",
                Instant.now(),
                "corr-999"
        );
        EventEnvelope<WalletDebitRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.debit-requested.v1",
                "v1",
                Instant.now(),
                "corr-999",
                "wagering-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(deadLetterPublisher.published).isFalse();
    }

    @Test
    void routesUnexpectedDebitErrorsToDeadLetter() throws Exception {
        walletApplicationService.throwSystemError = true;
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                "req-500",
                "wallet-500",
                "acct-500",
                BigDecimal.valueOf(22.50),
                "HKD",
                "bet-500",
                "BET_STAKE",
                Instant.now(),
                "corr-500"
        );
        EventEnvelope<WalletDebitRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.debit-requested.v1",
                "v1",
                Instant.now(),
                "corr-500",
                "wagering-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(deadLetterPublisher.published).isTrue();
        assertThat(deadLetterPublisher.lastEnvelope.eventType()).isEqualTo(envelope.eventType());
        assertThat(deadLetterPublisher.lastEnvelope.correlationId()).isEqualTo(envelope.correlationId());
        assertThat(deadLetterPublisher.lastEnvelope.payload()).isInstanceOf(WalletDebitRequestedData.class);
        assertThat(((WalletDebitRequestedData) deadLetterPublisher.lastEnvelope.payload()).requestId()).isEqualTo("req-500");
    }

    @Test
    void ignoresOutOfScopeEventTypeWithoutDeadLetter() throws Exception {
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                "req-skip",
                "wallet-skip",
                "acct-skip",
                BigDecimal.ONE,
                "HKD",
                "bet-skip",
                "BET_STAKE",
                Instant.now(),
                "corr-skip"
        );
        EventEnvelope<WalletDebitRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.refund-requested.v1",
                "v1",
                Instant.now(),
                "corr-skip",
                "wagering-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(walletApplicationService.lastCommand).isNull();
        assertThat(deadLetterPublisher.published).isFalse();
    }

    private static final class RecordingWalletApplicationService extends WalletApplicationService {

        private DebitWalletCommand lastCommand;
        private boolean throwInsufficientFunds;
        private boolean throwSystemError;

        private RecordingWalletApplicationService() {
            super(new NoopWalletRepository(), new NoopWalletEventGateway());
        }

        @Override
        public WalletOperationResult debit(DebitWalletCommand command) {
            this.lastCommand = command;
            if (throwInsufficientFunds) {
                throw new WalletInsufficientFundsException(command.walletId(), BigDecimal.ONE, command.amount());
            }
            if (throwSystemError) {
                throw new RuntimeException("debit failure");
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

        @Override
        public void publish(EventEnvelope<?> envelope, String errorReason, String idempotencyKey, Throwable cause) {
            this.published = true;
            this.lastEnvelope = envelope;
        }
    }
}
