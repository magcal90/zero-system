package com.zero.wallet.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.ReceivableCreatedData;
import com.zero.common.domain.events.wallet.ReceivableReducedData;
import com.zero.common.domain.events.wallet.ReceivableSettledData;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.wallet.domain.application.service.model.WalletReceivable;
import com.zero.wallet.domain.core.Wallet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WalletRectificationServiceTest {

    private InMemoryWalletRepository walletRepository;
    private InMemoryWalletReceivableRepository receivableRepository;
    private InMemoryWalletAdjustmentProcessingRepository processingRepository;
    private RecordingWalletEventGateway eventGateway;
    private WalletRectificationService service;

    @BeforeEach
    void setUp() {
        walletRepository = new InMemoryWalletRepository();
        receivableRepository = new InMemoryWalletReceivableRepository();
        processingRepository = new InMemoryWalletAdjustmentProcessingRepository();
        eventGateway = new RecordingWalletEventGateway();
        service = new WalletRectificationService(walletRepository, receivableRepository, processingRepository, eventGateway);
    }

    @Test
    void negativeDeltaCreatesReceivable() {
        walletRepository.save(Wallet.restore("wallet-1", "acct-1", "HKD", BigDecimal.valueOf(10), List.of()));

        service.handle(new HandleBetAdjustmentCommand(
                "adj-1", "corr-1", "acct-1", "bet-1", "race-1", "pool-1",
                1, 2, new BigDecimal("-5.00"), "HKD", "WALLET_ACCOUNT", "RECTIFIABLE", Instant.parse("2025-01-01T00:00:00Z")
        ));

        assertThat(receivableRepository.storage).hasSize(1);
        assertThat(eventGateway.receivableCreatedEvents).hasSize(1);
        assertThat(eventGateway.receivableCreatedEvents.getFirst().payload().amount()).isEqualByComparingTo("5.00");
    }

    @Test
    void duplicateAdjustmentReplayIsNoop() {
        walletRepository.save(Wallet.restore("wallet-1", "acct-1", "HKD", BigDecimal.valueOf(10), List.of()));
        HandleBetAdjustmentCommand command = new HandleBetAdjustmentCommand(
                "adj-dup", "corr-dup", "acct-1", "bet-2", "race-2", "pool-2",
                1, 2, new BigDecimal("-3.00"), "HKD", "WALLET_ACCOUNT", "RECTIFIABLE", Instant.parse("2025-01-01T00:00:00Z")
        );

        service.handle(command);
        service.handle(command);

        assertThat(eventGateway.receivableCreatedEvents).hasSize(1);
        assertThat(receivableRepository.storage).hasSize(1);
    }

    @Test
    void positiveDeltaReducesAndSettlesReceivable() {
        walletRepository.save(Wallet.restore("wallet-1", "acct-1", "HKD", BigDecimal.ZERO, List.of()));
        WalletReceivable receivable = new WalletReceivable(
                "rec-1", "acct-1", "wallet-1",
                new BigDecimal("8.00"), new BigDecimal("8.00"), "HKD",
                "bet-old", "race-old", "pool-old",
                1, 2, "adj-old", "ACTIVE",
                Instant.parse("2025-01-01T00:00:00Z"), null
        );
        receivableRepository.save(receivable);

        service.handle(new HandleBetAdjustmentCommand(
                "adj-pos", "corr-pos", "acct-1", "bet-3", "race-3", "pool-3",
                2, 3, new BigDecimal("8.00"), "HKD", "WALLET_ACCOUNT", "RECTIFIABLE", Instant.parse("2025-01-01T00:10:00Z")
        ));

        assertThat(eventGateway.receivableReducedEvents).hasSize(1);
        assertThat(eventGateway.receivableSettledEvents).hasSize(1);
        assertThat(eventGateway.walletCreditedEvents).isEmpty();
    }

    @Test
    void retailCashProtectedPathNoopWhenAccountMissing() {
        service.handle(new HandleBetAdjustmentCommand(
                "adj-retail", "corr-retail", null, "bet-r", "race-r", "pool-r",
                1, 2, new BigDecimal("-2.00"), "HKD", "RETAIL_CASH", "BETTOR_FINAL", Instant.parse("2025-01-01T00:00:00Z")
        ));

        assertThat(eventGateway.receivableCreatedEvents).isEmpty();
        assertThat(receivableRepository.storage).isEmpty();
    }

    @Test
    void legacyFallbackUsesAccountWhenChannelFinalityMissing() {
        walletRepository.save(Wallet.restore("wallet-1", "acct-1", "HKD", BigDecimal.valueOf(10), List.of()));

        service.handle(new HandleBetAdjustmentCommand(
                "adj-legacy", "corr-legacy", "acct-1", "bet-legacy", "race-legacy", "pool-legacy",
                1, 2, new BigDecimal("-2.00"), "HKD", null, null, Instant.parse("2025-01-01T00:00:00Z")
        ));

        assertThat(eventGateway.receivableCreatedEvents).hasSize(1);
    }

    @Test
    void usesDeterministicIdentityForReceivableAndProcessing() {
        walletRepository.save(Wallet.restore("wallet-1", "acct-1", "HKD", BigDecimal.valueOf(10), List.of()));

        service.handle(new HandleBetAdjustmentCommand(
                "adj-det", "corr-det", "acct-1", "bet-det", "race-det", "pool-det",
                1, 2, new BigDecimal("-1.50"), "HKD", "WALLET_ACCOUNT", "RECTIFIABLE", Instant.parse("2025-01-01T00:00:00Z")
        ));

        String expectedIdentity = "wallet-1|bet-det|pool-det|1|2";
        String expectedReceivableId = UUID.nameUUIDFromBytes(expectedIdentity.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();
        assertThat(receivableRepository.storage).containsKey(expectedReceivableId);
        assertThat(processingRepository.processed).containsKey(expectedIdentity);
    }

    private static final class InMemoryWalletRepository implements WalletRepository {
        private final Map<String, Wallet> storage = new HashMap<>();

        @Override
        public Optional<Wallet> findByWalletId(String walletId) {
            return Optional.ofNullable(storage.get(walletId));
        }

        @Override
        public Optional<Wallet> findByAccountId(String accountId) {
            return storage.values().stream().filter(wallet -> wallet.accountId().equals(accountId)).findFirst();
        }

        @Override
        public void save(Wallet wallet) {
            storage.put(wallet.walletId(), wallet);
        }
    }

    private static final class InMemoryWalletReceivableRepository implements WalletReceivableRepository {
        private final Map<String, WalletReceivable> storage = new HashMap<>();

        @Override
        public Optional<WalletReceivable> findByIdentity(String walletId, String betId, String poolId, int fromDividendVersion, int toDividendVersion) {
            return storage.values().stream()
                    .filter(r -> r.walletId().equals(walletId)
                            && r.betId().equals(betId)
                            && r.poolId().equals(poolId)
                            && r.fromDividendVersion() == fromDividendVersion
                            && r.toDividendVersion() == toDividendVersion)
                    .findFirst();
        }

        @Override
        public List<WalletReceivable> findActiveByWalletIdOrderByCreatedAtAsc(String walletId) {
            return storage.values().stream()
                    .filter(r -> r.walletId().equals(walletId) && r.isActive())
                    .sorted(java.util.Comparator.comparing(WalletReceivable::createdAt))
                    .toList();
        }

        @Override
        public void save(WalletReceivable receivable) {
            storage.put(receivable.receivableId(), receivable);
        }
    }

    private static final class InMemoryWalletAdjustmentProcessingRepository implements WalletAdjustmentProcessingRepository {
        private final Map<String, String> processed = new HashMap<>();

        @Override
        public boolean isProcessed(String adjustmentIdentity) {
            return processed.containsKey(adjustmentIdentity);
        }

        @Override
        public void markProcessed(String adjustmentIdentity, String walletId, String adjustmentEventId) {
            processed.put(adjustmentIdentity, adjustmentEventId);
        }
    }

    private static final class RecordingWalletEventGateway implements WalletEventGateway {
        private final List<EventEnvelope<WalletCreditedData>> walletCreditedEvents = new ArrayList<>();
        private final List<EventEnvelope<ReceivableCreatedData>> receivableCreatedEvents = new ArrayList<>();
        private final List<EventEnvelope<ReceivableReducedData>> receivableReducedEvents = new ArrayList<>();
        private final List<EventEnvelope<ReceivableSettledData>> receivableSettledEvents = new ArrayList<>();

        @Override
        public void publishWalletDebited(EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitedData> envelope) {
        }

        @Override
        public void publishWalletCredited(EventEnvelope<WalletCreditedData> envelope) {
            walletCreditedEvents.add(envelope);
        }

        @Override
        public void publishWalletRefunded(EventEnvelope<com.zero.common.domain.events.wallet.WalletRefundedData> envelope) {
        }

        @Override
        public void publishWalletDebitFailed(EventEnvelope<com.zero.common.domain.events.wallet.WalletDebitFailedData> envelope) {
        }

        @Override
        public void publishReceivableCreated(EventEnvelope<ReceivableCreatedData> envelope) {
            receivableCreatedEvents.add(envelope);
        }

        @Override
        public void publishReceivableReduced(EventEnvelope<ReceivableReducedData> envelope) {
            receivableReducedEvents.add(envelope);
        }

        @Override
        public void publishReceivableSettled(EventEnvelope<ReceivableSettledData> envelope) {
            receivableSettledEvents.add(envelope);
        }
    }
}
