package com.zero.wallet.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.BetAdjustmentReason;
import com.zero.wallet.domain.application.service.HandleBetAdjustmentCommand;
import com.zero.wallet.domain.application.service.WalletRectificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BetAdjustmentComputedConsumerTest {

    private RecordingWalletRectificationService rectificationService;
    private BetAdjustmentComputedConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        rectificationService = new RecordingWalletRectificationService();
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // no-op for unit test
            }
        };
        consumer = new BetAdjustmentComputedConsumer(
                rectificationService,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void convertsEnvelopeIntoAdjustmentCommand() throws Exception {
        BetAdjustmentComputedData payload = new BetAdjustmentComputedData(
                "bet-1",
                "ticket-1",
                "acct-1",
                "race-1",
                "pool-1",
                1,
                2,
                new BigDecimal("20.00"),
                new BigDecimal("15.00"),
                new BigDecimal("-5.00"),
                BetAdjustmentReason.RESULT_RECTIFIED,
                Instant.parse("2025-01-01T00:00:00Z"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE"
        );
        EventEnvelope<BetAdjustmentComputedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "bet.adjustment.computed.v1",
                "v1",
                Instant.now(),
                "corr-1",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(rectificationService.lastCommand).isNotNull();
        assertThat(rectificationService.lastCommand.accountId()).isEqualTo("acct-1");
        assertThat(rectificationService.lastCommand.delta()).isEqualByComparingTo("-5.00");
        assertThat(rectificationService.lastCommand.payoutChannel()).isEqualTo("WALLET_ACCOUNT");
        assertThat(rectificationService.lastCommand.bettorFinality()).isEqualTo("RECTIFIABLE");
    }

    @Test
    void ignoresNonAdjustmentEventTypes() throws Exception {
        BetAdjustmentComputedData payload = new BetAdjustmentComputedData(
                "bet-2",
                "ticket-2",
                "acct-2",
                "race-2",
                "pool-2",
                1,
                2,
                new BigDecimal("20.00"),
                new BigDecimal("25.00"),
                new BigDecimal("5.00"),
                BetAdjustmentReason.RESULT_RECTIFIED,
                Instant.parse("2025-01-01T00:00:00Z"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE"
        );
        EventEnvelope<BetAdjustmentComputedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.settlement.completed.v1",
                "v1",
                Instant.now(),
                "corr-2",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(rectificationService.lastCommand).isNull();
    }

    @Test
    void ignoresNonAdjustmentEventTypesWithoutUnpackingAdjustmentPayload() throws Exception {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.settlement.completed.v1",
                "v1",
                Instant.now(),
                "corr-ignored",
                "settlement-service",
                Map.of("settlementId", "settle-1", "poolId", "pool-1")
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(rectificationService.lastCommand).isNull();
    }

    @Test
    void acceptsLegacyAdjustmentEventTypeForCompatibility() throws Exception {
        BetAdjustmentComputedData payload = new BetAdjustmentComputedData(
                "bet-legacy",
                "ticket-legacy",
                "acct-legacy",
                "race-legacy",
                "pool-legacy",
                1,
                2,
                new BigDecimal("5.00"),
                new BigDecimal("3.00"),
                new BigDecimal("-2.00"),
                BetAdjustmentReason.RESULT_RECTIFIED,
                Instant.parse("2025-01-01T00:00:00Z"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE"
        );
        EventEnvelope<BetAdjustmentComputedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "bet-adjustment.computed.v1",
                "v1",
                Instant.now(),
                "corr-legacy",
                "settlement-service",
                payload
        );

        consumer.onMessage(objectMapper.writeValueAsBytes(envelope));

        assertThat(rectificationService.lastCommand).isNotNull();
        assertThat(rectificationService.lastCommand.betId()).isEqualTo("bet-legacy");
    }

    private static final class RecordingWalletRectificationService extends WalletRectificationService {

        private HandleBetAdjustmentCommand lastCommand;

        private RecordingWalletRectificationService() {
            super(new NoopWalletRepository(),
                    new NoopWalletReceivableRepository(),
                    new NoopWalletAdjustmentProcessingRepository(),
                    new NoopWalletEventGateway());
        }

        @Override
        public void handle(HandleBetAdjustmentCommand command) {
            this.lastCommand = command;
        }
    }

    private static final class NoopWalletRepository implements com.zero.wallet.domain.application.service.WalletRepository {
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
        }
    }

    private static final class NoopWalletReceivableRepository implements com.zero.wallet.domain.application.service.WalletReceivableRepository {
        @Override
        public java.util.Optional<com.zero.wallet.domain.application.service.model.WalletReceivable> findByIdentity(String walletId, String betId, String poolId, int fromDividendVersion, int toDividendVersion) {
            return java.util.Optional.empty();
        }

        @Override
        public java.util.List<com.zero.wallet.domain.application.service.model.WalletReceivable> findActiveByWalletIdOrderByCreatedAtAsc(String walletId) {
            return java.util.List.of();
        }

        @Override
        public void save(com.zero.wallet.domain.application.service.model.WalletReceivable receivable) {
        }
    }

    private static final class NoopWalletAdjustmentProcessingRepository implements com.zero.wallet.domain.application.service.WalletAdjustmentProcessingRepository {
        @Override
        public boolean isProcessed(String adjustmentIdentity) {
            return false;
        }

        @Override
        public void markProcessed(String adjustmentIdentity, String walletId, String adjustmentEventId) {
        }
    }

    private static final class NoopWalletEventGateway implements com.zero.wallet.domain.application.service.WalletEventGateway {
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
}
