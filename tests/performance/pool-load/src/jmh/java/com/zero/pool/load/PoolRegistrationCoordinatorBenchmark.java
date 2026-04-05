package com.zero.pool.load;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.pool.domain.application.service.PendingBetRepository;
import com.zero.pool.domain.application.service.PoolDefinitionRepository;
import com.zero.pool.domain.application.service.PoolEventGateway;
import com.zero.pool.domain.application.service.PoolManagementService;
import com.zero.pool.domain.application.service.PoolOddsProjectionWriter;
import com.zero.pool.domain.application.service.PoolOddsView;
import com.zero.pool.domain.application.service.PoolRecordingService;
import com.zero.pool.domain.application.service.PoolRegistrationCoordinator;
import com.zero.pool.domain.application.service.PoolRepository;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolLedger;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
@Fork(value = 1, jvmArgsAppend = {"-Xms512m", "-Xmx512m"})
@State(Scope.Benchmark)
public class PoolRegistrationCoordinatorBenchmark {

    private PoolRegistrationCoordinator coordinator;
    private InMemoryPendingRepository pendingRepository;
    private AtomicLong seq;

    @Setup(Level.Trial)
    public void setup() {
        InMemoryPoolRepository poolRepository = new InMemoryPoolRepository();
        InMemoryPoolDefinitionRepository definitionRepository = new InMemoryPoolDefinitionRepository();
        pendingRepository = new InMemoryPendingRepository();
        InMemoryProjectionWriter projectionWriter = new InMemoryProjectionWriter();
        PoolEventGateway eventGateway = new NoOpPoolEventGateway();

        PoolDefinition definition = PoolDefinition.create(
                "pool-1",
                "race-1",
                BetPoolType.WIN,
                new BigDecimal("0.18"),
                BigDecimal.ONE,
                "HKD"
        );
        definition.activate();
        definitionRepository.save(definition);
        poolRepository.save(PoolLedger.create("pool-1", "WIN"));

        PoolRecordingService recordingService = new PoolRecordingService(poolRepository, eventGateway);
        coordinator = new PoolRegistrationCoordinator(
                recordingService,
                eventGateway,
                definitionRepository,
                pendingRepository,
                projectionWriter
        );
        seq = new AtomicLong();
    }

    @TearDown(Level.Iteration)
    public void cleanupIteration() {
        pendingRepository.clear();
    }

    @Benchmark
    public void registerBet() {
        long id = seq.incrementAndGet();
        BetPlacedData bet = createBet(id);
        WalletDebitedData wallet = createWalletDebit(id);
        pendingRepository.save(bet);
        coordinator.completeRegistration(bet, wallet);
    }

    private BetPlacedData createBet(long id) {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                Map.of("runner", "1")
        );
        BigDecimal stake = BigDecimal.valueOf(10.0 + (id % 5));
        return new BetPlacedData(
                "ticket-" + id,
                "bet-" + id,
                "acct-" + (id % 100),
                "pool-1",
                selection,
                stake,
                "HKD",
                "ONLINE",
                "ACCEPTED",
                Instant.now()
        );
    }

    private WalletDebitedData createWalletDebit(long id) {
        BigDecimal amount = BigDecimal.valueOf(10.0 + (id % 5));
        return new WalletDebitedData(
                "wallet-" + (id % 100),
                "acct-" + (id % 100),
                "txn-" + id,
                amount,
                BigDecimal.valueOf(1000).subtract(amount),
                "HKD",
                "bet-" + id,
                Instant.now()
        );
    }

    // --- In-memory adapters for benchmarking ---

    private static final class InMemoryPoolRepository implements PoolRepository {
        private final Map<String, PoolLedger> store = new ConcurrentHashMap<>();

        @Override
        public Optional<PoolLedger> findByPoolId(String poolId) {
            return Optional.ofNullable(store.get(poolId));
        }

        @Override
        public void save(PoolLedger ledger) {
            store.put(ledger.snapshot().poolId(), ledger);
        }
    }

    private static final class InMemoryPoolDefinitionRepository implements PoolDefinitionRepository {
        private final Map<String, PoolDefinition> store = new ConcurrentHashMap<>();

        @Override
        public void save(PoolDefinition pool) {
            store.put(pool.poolId(), pool);
        }

        @Override
        public Optional<PoolDefinition> findByPoolId(String poolId) {
            return Optional.ofNullable(store.get(poolId));
        }
    }

    private static final class InMemoryPendingRepository implements PendingBetRepository {
        private final Map<String, BetPlacedData> store = new ConcurrentHashMap<>();

        @Override
        public void save(BetPlacedData betPlacedData) {
            store.put(betPlacedData.betId(), betPlacedData);
        }

        @Override
        public Optional<BetPlacedData> findByBetId(String betId) {
            return Optional.ofNullable(store.get(betId));
        }

        @Override
        public Optional<BetPlacedData> findByTicketId(String ticketId) {
            return store.values().stream()
                    .filter(bet -> ticketId.equals(bet.ticketId()))
                    .findFirst();
        }

        @Override
        public void delete(String betId) {
            store.remove(betId);
        }

        void clear() {
            store.clear();
        }
    }

    private static final class InMemoryProjectionWriter implements PoolOddsProjectionWriter {
        private final Map<String, PoolOddsView> store = new ConcurrentHashMap<>();

        @Override
        public void write(PoolOddsView view) {
            store.put(view.poolId(), view);
        }

        @Override
        public Optional<PoolOddsView> find(String poolId) {
            return Optional.ofNullable(store.get(poolId));
        }
    }

    private static final class NoOpPoolEventGateway implements PoolEventGateway {
        @Override public void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope) { }
        @Override public void publishPoolSnapshot(EventEnvelope<PoolSnapshotData> envelope) { }
        @Override public void publishBetRegistered(EventEnvelope<BetRegisteredData> envelope) { }
        @Override public void publishBetRejected(EventEnvelope<BetRejectedData> envelope) { }
        @Override public void publishPoolRegisterAccepted(EventEnvelope<com.zero.common.domain.events.pool.PoolRegisterAcceptedData> envelope) { }
        @Override public void publishPoolRegisterRejected(EventEnvelope<com.zero.common.domain.events.pool.PoolRegisterRejectedData> envelope) { }
        @Override public void publishPoolTotalsUpdated(EventEnvelope<com.zero.common.domain.events.pool.PoolTotalsUpdatedData> envelope) { }
    }
}
