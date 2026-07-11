package com.zero.tests.unit.canonical;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.events.pool.PoolUpdatedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.common.domain.events.settlement.LegSettledData;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.settlement.domain.core.resulting.DividendCalculator;
import com.zero.settlement.domain.core.resulting.DividendDeclaration;
import com.zero.eventinfo.application.port.in.command.BetRegisteredProjectionCommand;
import com.zero.eventinfo.application.port.in.command.PoolTotalsProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceCreatedProjectionCommand;
import com.zero.eventinfo.application.service.RaceProjectionService;
import com.zero.eventinfo.domain.model.RaceView;
import com.zero.eventinfo.domain.spi.RaceViewRepository;
import com.zero.pool.domain.application.service.PoolEventGateway;
import com.zero.pool.domain.application.service.PoolRecordingService;
import com.zero.pool.domain.application.service.PoolRepository;
import com.zero.pool.domain.core.PoolLedger;
import com.zero.pool.domain.core.PoolSnapshot;
import com.zero.settlement.domain.application.service.SettlementEventGateway;
import com.zero.settlement.domain.application.service.SettlementProcessingService;
import com.zero.settlement.domain.application.service.SettlementRepository;
import com.zero.settlement.domain.application.service.WalletSettlementGateway;
import com.zero.settlement.domain.application.service.model.SettledBetBasis;
import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.PlaceForecastDeadHeatTable;
import com.zero.settlement.domain.core.SettlementBet;
import com.zero.settlement.domain.core.SettlementCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CanonicalSelectionScenarioTest {

    @Test
    void multiRunnerWinUsesSameCanonicalSelectionKeyAcrossPoolDividendSettlementAndEventInfo() {
        UUID raceId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID poolId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        Instant placedAt = Instant.parse("2025-01-01T00:00:00Z");
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-win-1",
                "bet-win-1",
                "acct-win-1",
                poolId.toString(),
                new BetSelection(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(0b111L), null, Map.of()),
                new BigDecimal("30.00"),
                "HKD",
                "ONLINE",
                "ACCEPTED",
                placedAt
        );

        RecordingPoolRepository poolRepository = new RecordingPoolRepository();
        RecordingPoolEventGateway poolGateway = new RecordingPoolEventGateway();
        PoolRecordingService poolRecordingService = new PoolRecordingService(poolRepository, poolGateway, Clock.systemUTC());

        PoolRecordingService.PoolRecordResult poolResult = poolRecordingService.record(betPlaced);
        PoolSnapshot poolSnapshot = poolResult.snapshot();

        assertThat(poolSnapshot.selectionTotals())
                .containsEntry("WIN:1", new BigDecimal("10.000000"))
                .containsEntry("WIN:2", new BigDecimal("10.000000"))
                .containsEntry("WIN:3", new BigDecimal("10.000000"));

        DividendDeclaration dividend = new DividendCalculator().declare(new DividendCalculator.DividendContext(
                poolId.toString(),
                raceId.toString(),
                "WIN",
                new BigDecimal("30.00"),
                new BigDecimal("30.00"),
                selectionTotalsByResolvedKey(poolSnapshot.selectionTotals()),
                List.of(new RaceRunnerResult(1, "2", false)),
                Instant.parse("2025-01-01T00:05:00Z"),
                "rules-v1",
                "HKD"
        ));

        assertThat(dividend.dividends())
                .containsEntry(2, new BigDecimal("3.00"))
                .doesNotContainKeys(1, 3);

        RecordingSettlementRepository settlementRepository = new RecordingSettlementRepository();
        RecordingSettlementEventGateway settlementGateway = new RecordingSettlementEventGateway();
        SettlementProcessingService settlementService = new SettlementProcessingService(
                settlementRepository,
                settlementGateway,
                WalletSettlementGateway.noop(),
                new SettlementCalculator(),
                PlaceForecastDeadHeatTable.loadDefault(),
                Clock.systemUTC()
        );

        settlementService.recordBet(betPlaced, "corr-win-1");
        assertThat(settlementRepository.savedBets)
                .extracting(SettlementBet::selectionKey)
                .containsExactly("WIN:1", "WIN:2", "WIN:3");

        settlementService.settle(new DividendDeclaredData(
                poolId.toString(),
                raceId.toString(),
                dividend.declaredAt(),
                dividend.dividends(),
                List.of(new DividendDeclaredData.SelectionDividend("WIN:2", new BigDecimal("3.00"))),
                dividend.ruleVersion(),
                dividend.roundingMode(),
                dividend.currency(),
                dividend.carryForwardAmount(),
                dividend.carryForward(),
                1,
                1,
                0
        ));

        assertThat(settlementRepository.recordedOutcomes)
                .filteredOn(outcome -> outcome.betId().equals("bet-win-1::WIN:2"))
                .singleElement()
                .satisfies(outcome -> assertThat(outcome.payout()).isEqualByComparingTo("30.00"));
        assertThat(settlementGateway.betSettledEvents)
                .filteredOn(envelope -> "WIN:2".equals(envelope.payload().selectionKey()))
                .singleElement()
                .satisfies(envelope -> assertThat(envelope.payload().payoutAmount()).isEqualByComparingTo("30.00"));

        RecordingRaceViewRepository raceViewRepository = new RecordingRaceViewRepository();
        RaceProjectionService projectionService = new RaceProjectionService(raceViewRepository);
        projectionService.onRaceCreated(new RaceCreatedProjectionCommand(
                raceId,
                UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"),
                1,
                OffsetDateTime.of(2025, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC),
                "Meeting",
                "Venue",
                placedAt
        ));
        projectionService.onPoolTotalsUpdated(new PoolTotalsProjectionCommand(
                raceId,
                poolId,
                "WIN",
                0L,
                placedAt
        ));
        projectionService.onBetRegistered(new BetRegisteredProjectionCommand(
                poolId,
                30_00L,
                "WIN:2",
                10_00L,
                Instant.parse("2025-01-01T00:01:00Z")
        ));

        RaceView raceView = raceViewRepository.findById(raceId).orElseThrow();
        assertThat(raceView.pool(poolId).selectionTotalsCents())
                .containsEntry("WIN:2", 10_00L);
        assertThat(raceView.totalStakeCents()).isEqualTo(30_00L);
    }

    @Test
    void forecastBoxUsesUnorderedCanonicalSelectionKeyAcrossServices() {
        assertCanonicalExoticScenario(
                BetPoolType.FORECAST,
                SelectionFormat.BOX,
                List.of(0b111L, 0b111L),
                new BigDecimal("30.00"),
                List.of(
                        new RaceRunnerResult(1, "2", false),
                        new RaceRunnerResult(2, "1", false),
                        new RaceRunnerResult(3, "3", false)
                ),
                Map.of(
                        "FORECAST:1,2", new BigDecimal("10.000000"),
                        "FORECAST:1,3", new BigDecimal("10.000000"),
                        "FORECAST:2,3", new BigDecimal("10.000000")
                ),
                "FORECAST:1,2",
                new BigDecimal("3.00"),
                new BigDecimal("30.00")
        );
    }

    @Test
    void placeForecastSimpleUsesUnorderedCanonicalSelectionKeyAcrossServices() {
        assertCanonicalExoticScenario(
                BetPoolType.PLACE_FORECAST,
                SelectionFormat.BOX,
                List.of(0b111L, 0b111L),
                new BigDecimal("30.00"),
                List.of(
                        new RaceRunnerResult(1, "2", false),
                        new RaceRunnerResult(2, "1", false),
                        new RaceRunnerResult(3, "3", false)
                ),
                Map.of(
                        "PLACE_FORECAST:1,2", new BigDecimal("10.000000"),
                        "PLACE_FORECAST:1,3", new BigDecimal("10.000000"),
                        "PLACE_FORECAST:2,3", new BigDecimal("10.000000")
                ),
                "PLACE_FORECAST:1,2",
                new BigDecimal("1.00"),
                new BigDecimal("10.00")
        );
    }

    @Test
    void tierceBoxUsesOrderedExactCanonicalSelectionKeyAcrossServices() {
        assertCanonicalExoticScenario(
                BetPoolType.TIERCE,
                SelectionFormat.BOX,
                List.of(0b111L, 0b111L, 0b111L),
                new BigDecimal("60.00"),
                List.of(
                        new RaceRunnerResult(1, "1", false),
                        new RaceRunnerResult(2, "3", false),
                        new RaceRunnerResult(3, "2", false)
                ),
                Map.of(
                        "TIERCE:1-2-3", new BigDecimal("10.000000"),
                        "TIERCE:1-3-2", new BigDecimal("10.000000"),
                        "TIERCE:2-1-3", new BigDecimal("10.000000"),
                        "TIERCE:2-3-1", new BigDecimal("10.000000"),
                        "TIERCE:3-1-2", new BigDecimal("10.000000"),
                        "TIERCE:3-2-1", new BigDecimal("10.000000")
                ),
                "TIERCE:1-3-2",
                new BigDecimal("6.00"),
                new BigDecimal("60.00")
        );
    }

    @Test
    void trioBoxUsesUnorderedCanonicalSelectionKeyAcrossServices() {
        assertCanonicalExoticScenario(
                BetPoolType.TRIO,
                SelectionFormat.BOX,
                List.of(0b1111L, 0b1111L, 0b1111L),
                new BigDecimal("40.00"),
                List.of(
                        new RaceRunnerResult(1, "2", false),
                        new RaceRunnerResult(2, "1", false),
                        new RaceRunnerResult(3, "3", false),
                        new RaceRunnerResult(4, "4", false)
                ),
                Map.of(
                        "TRIO:1,2,3", new BigDecimal("10.000000"),
                        "TRIO:1,2,4", new BigDecimal("10.000000"),
                        "TRIO:1,3,4", new BigDecimal("10.000000"),
                        "TRIO:2,3,4", new BigDecimal("10.000000")
                ),
                "TRIO:1,2,3",
                new BigDecimal("4.00"),
                new BigDecimal("40.00")
        );
    }

    @Test
    void quartetSimpleUsesOrderedExactCanonicalSelectionKeyAcrossServices() {
        assertCanonicalExoticScenario(
                BetPoolType.QUARTET,
                SelectionFormat.SIMPLE,
                List.of(1L, 2L, 4L, 8L),
                new BigDecimal("12.00"),
                List.of(
                        new RaceRunnerResult(1, "1", false),
                        new RaceRunnerResult(2, "2", false),
                        new RaceRunnerResult(3, "3", false),
                        new RaceRunnerResult(4, "4", false)
                ),
                Map.of("QUARTET:1-2-3-4", new BigDecimal("12.000000")),
                "QUARTET:1-2-3-4",
                new BigDecimal("1.00"),
                new BigDecimal("12.00")
        );
    }

    private void assertCanonicalExoticScenario(BetPoolType poolType,
                                               SelectionFormat selectionFormat,
                                               List<Long> placeMasks,
                                               BigDecimal stake,
                                               List<RaceRunnerResult> placings,
                                               Map<String, BigDecimal> expectedSelectionTotals,
                                               String winningSelectionKey,
                                               BigDecimal expectedDividend,
                                               BigDecimal expectedPayout) {
        UUID raceId = UUID.randomUUID();
        UUID poolId = UUID.randomUUID();
        Instant placedAt = Instant.parse("2025-01-01T01:00:00Z");
        String betId = "bet-" + poolType.name().toLowerCase();
        BetPlacedData betPlaced = new BetPlacedData(
                "ticket-" + poolType.name().toLowerCase(),
                betId,
                "acct-" + poolType.name().toLowerCase(),
                poolId.toString(),
                new BetSelection(poolType, selectionFormat, placeMasks, null, Map.of()),
                stake,
                "HKD",
                "ONLINE",
                "ACCEPTED",
                placedAt
        );

        RecordingPoolRepository poolRepository = new RecordingPoolRepository();
        PoolRecordingService poolRecordingService = new PoolRecordingService(
                poolRepository,
                new RecordingPoolEventGateway(),
                Clock.systemUTC()
        );
        PoolSnapshot poolSnapshot = poolRecordingService.record(betPlaced).snapshot();

        assertThat(poolSnapshot.selectionTotals()).containsAllEntriesOf(expectedSelectionTotals);

        DividendDeclaration dividend = new DividendCalculator().declare(new DividendCalculator.DividendContext(
                poolId.toString(),
                raceId.toString(),
                poolType.name(),
                stake,
                stake,
                selectionTotalsByResolvedKey(poolSnapshot.selectionTotals()),
                placings,
                Instant.parse("2025-01-01T01:05:00Z"),
                "rules-v1",
                "HKD"
        ));
        assertThat(dividend.dividends().values()).contains(expectedDividend);

        RecordingSettlementRepository settlementRepository = new RecordingSettlementRepository();
        RecordingSettlementEventGateway settlementGateway = new RecordingSettlementEventGateway();
        SettlementProcessingService settlementService = new SettlementProcessingService(
                settlementRepository,
                settlementGateway,
                WalletSettlementGateway.noop(),
                new SettlementCalculator(),
                PlaceForecastDeadHeatTable.loadDefault(),
                Clock.systemUTC()
        );

        settlementService.recordBet(betPlaced, "corr-" + poolType.name().toLowerCase());
        assertThat(settlementRepository.savedBets)
                .extracting(SettlementBet::selectionKey)
                .containsAll(expectedSelectionTotals.keySet());

        settlementService.settle(new DividendDeclaredData(
                poolId.toString(),
                raceId.toString(),
                dividend.declaredAt(),
                dividend.dividends(),
                List.of(new DividendDeclaredData.SelectionDividend(winningSelectionKey, expectedDividend)),
                dividend.ruleVersion(),
                dividend.roundingMode(),
                dividend.currency(),
                dividend.carryForwardAmount(),
                dividend.carryForward(),
                1,
                1,
                0
        ));

        String expectedSettlementBetId = expectedSelectionTotals.size() == 1
                ? betId
                : betId + "::" + winningSelectionKey;
        assertThat(settlementRepository.recordedOutcomes)
                .filteredOn(outcome -> outcome.betId().equals(expectedSettlementBetId))
                .singleElement()
                .satisfies(outcome -> assertThat(outcome.payout()).isEqualByComparingTo(expectedPayout));
        assertThat(settlementGateway.betSettledEvents)
                .filteredOn(envelope -> winningSelectionKey.equals(envelope.payload().selectionKey()))
                .singleElement()
                .satisfies(envelope -> assertThat(envelope.payload().payoutAmount()).isEqualByComparingTo(expectedPayout));

        RecordingRaceViewRepository raceViewRepository = new RecordingRaceViewRepository();
        RaceProjectionService projectionService = new RaceProjectionService(raceViewRepository);
        projectionService.onRaceCreated(new RaceCreatedProjectionCommand(
                raceId,
                UUID.randomUUID(),
                1,
                OffsetDateTime.of(2025, 1, 1, 1, 0, 0, 0, ZoneOffset.UTC),
                "Meeting",
                "Venue",
                placedAt
        ));
        projectionService.onPoolTotalsUpdated(new PoolTotalsProjectionCommand(
                raceId,
                poolId,
                poolType.name(),
                0L,
                placedAt
        ));
        projectionService.onBetRegistered(new BetRegisteredProjectionCommand(
                poolId,
                stake.movePointRight(2).longValueExact(),
                winningSelectionKey,
                expectedSelectionTotals.get(winningSelectionKey).movePointRight(2).longValue(),
                Instant.parse("2025-01-01T01:01:00Z")
        ));

        RaceView raceView = raceViewRepository.findById(raceId).orElseThrow();
        assertThat(raceView.pool(poolId).selectionTotalsCents())
                .containsEntry(winningSelectionKey, expectedSelectionTotals.get(winningSelectionKey).movePointRight(2).longValue());
    }

    private Map<Integer, BigDecimal> selectionTotalsByResolvedKey(Map<String, BigDecimal> selectionTotals) {
        Map<Integer, BigDecimal> totals = new LinkedHashMap<>();
        selectionTotals.forEach((selectionKey, total) -> {
            java.util.OptionalInt resolved = SelectionIndexResolver.resolveSelectionKey(selectionKey);
            if (resolved.isPresent()) {
                totals.put(resolved.getAsInt(), total);
            }
        });
        return totals;
    }

    private static final class RecordingPoolRepository implements PoolRepository {
        private PoolLedger ledger;

        @Override
        public Optional<PoolLedger> findByPoolId(String poolId) {
            return Optional.ofNullable(ledger);
        }

        @Override
        public void save(PoolLedger ledger) {
            this.ledger = ledger;
        }
    }

    private static final class RecordingPoolEventGateway implements PoolEventGateway {
        @Override
        public void publishPoolUpdated(EventEnvelope<PoolUpdatedData> envelope) {
        }

        @Override
        public void publishPoolSnapshot(EventEnvelope<PoolSnapshotData> envelope) {
        }

        @Override
        public void publishBetRegistered(EventEnvelope<BetRegisteredData> envelope) {
        }

        @Override
        public void publishBetRejected(EventEnvelope<BetRejectedData> envelope) {
        }

        @Override
        public void publishPoolRegisterAccepted(EventEnvelope<PoolRegisterAcceptedData> envelope) {
        }

        @Override
        public void publishPoolRegisterRejected(EventEnvelope<PoolRegisterRejectedData> envelope) {
        }

        @Override
        public void publishPoolTotalsUpdated(EventEnvelope<PoolTotalsUpdatedData> envelope) {
        }
    }

    private static final class RecordingSettlementRepository implements SettlementRepository {
        private final List<SettlementBet> savedBets = new ArrayList<>();
        private final List<BetSettlementOutcome> recordedOutcomes = new ArrayList<>();

        @Override
        public void saveBet(SettlementBet bet) {
            savedBets.add(bet);
        }

        @Override
        public List<SettlementBet> findBetsByPoolId(String poolId) {
            return savedBets.stream()
                    .filter(bet -> bet.poolId().equals(poolId))
                    .toList();
        }

        @Override
        public List<SettledBetBasis> findSettledBetsByPoolIdAndDividendVersion(String poolId, int dividendVersion) {
            return List.of();
        }

        @Override
        public boolean hasSettledBetsForPoolAndDividendVersion(String poolId, int dividendVersion) {
            return false;
        }

        @Override
        public void recordSettlement(String settlementId,
                                     String poolId,
                                     String raceId,
                                     List<SettlementBet> bets,
                                     List<BetSettlementOutcome> outcomes,
                                     BigDecimal totalPayout,
                                     String currency,
                                     Instant settledAt,
                                     int resultVersion,
                                     int dividendVersion,
                                     int previousDividendVersion) {
            recordedOutcomes.addAll(outcomes);
            savedBets.removeIf(bet -> bet.poolId().equals(poolId));
        }
    }

    private static final class RecordingSettlementEventGateway implements SettlementEventGateway {
        private final List<EventEnvelope<BetSettledData>> betSettledEvents = new ArrayList<>();

        @Override
        public void publishBetSettled(EventEnvelope<BetSettledData> envelope) {
            betSettledEvents.add(envelope);
        }

        @Override
        public void publishSettlementCompleted(EventEnvelope<SettlementCompletedData> envelope) {
        }

        @Override
        public void publishLegSettled(EventEnvelope<LegSettledData> envelope) {
        }
    }

    private static final class RecordingRaceViewRepository implements RaceViewRepository {
        private final Map<UUID, RaceView> store = new HashMap<>();

        @Override
        public RaceView save(RaceView raceView) {
            store.put(raceView.raceId(), raceView);
            return raceView;
        }

        @Override
        public Optional<RaceView> findById(UUID raceId) {
            return Optional.ofNullable(store.get(raceId));
        }

        @Override
        public Optional<RaceView> findByPoolId(UUID poolId) {
            return store.values().stream()
                    .filter(view -> view.pool(poolId) != null)
                    .findFirst();
        }

        @Override
        public List<RaceView> findByMeeting(UUID meetingId) {
            return List.of();
        }

        @Override
        public List<RaceView> findUpcoming(OffsetDateTime from, OffsetDateTime to) {
            return List.of();
        }

        @Override
        public List<RaceView> findByPhase(com.zero.eventinfo.domain.model.RacePhase phase) {
            return List.of();
        }
    }
}
