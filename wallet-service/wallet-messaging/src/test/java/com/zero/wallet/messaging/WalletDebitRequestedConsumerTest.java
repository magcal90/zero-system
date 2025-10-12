package com.zero.wallet.messaging;

import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.application.schema.SchemaRegistryResolver;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.wallet.domain.application.service.DebitWalletCommand;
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

class WalletDebitRequestedConsumerTest {

    private RecordingWalletApplicationService walletApplicationService;
    private WalletDebitRequestedConsumer consumer;

    @BeforeEach
    void setUp() {
        walletApplicationService = new RecordingWalletApplicationService();
        SchemaRegistryResolver resolver = new SchemaRegistryResolver();
        PayloadValidator payloadValidator = new PayloadValidator(resolver);
        consumer = new WalletDebitRequestedConsumer(walletApplicationService, new EnvelopeValidator(), payloadValidator);
    }

    @Test
    void convertsEnvelopeIntoDebitCommand() {
        WalletDebitRequestedData payload = new WalletDebitRequestedData(
                "wallet-42",
                "acct-42",
                BigDecimal.valueOf(12.50),
                "HKD",
                "bet-42",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        EventEnvelope<WalletDebitRequestedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "account.wallet.debit-requested.v1",
                "v1",
                Instant.now(),
                "corr-42",
                "wagering-service",
                payload
        );

        consumer.onMessage(envelope);

        assertThat(walletApplicationService.lastCommand).isNotNull();
        assertThat(walletApplicationService.lastCommand.walletId()).isEqualTo("wallet-42");
        assertThat(walletApplicationService.lastCommand.currency()).isEqualTo("HKD");
        assertThat(walletApplicationService.lastCommand.referenceId()).isEqualTo("bet-42");
    }

    private static final class RecordingWalletApplicationService extends WalletApplicationService {

        private DebitWalletCommand lastCommand;

        private RecordingWalletApplicationService() {
            super(new NoopWalletRepository(), new NoopWalletEventGateway());
        }

        @Override
        public WalletOperationResult debit(DebitWalletCommand command) {
            this.lastCommand = command;
            return new WalletOperationResult(command.walletId(), BigDecimal.ZERO, command.correlationId());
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
    }
}
