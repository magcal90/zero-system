package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.settlement.domain.core.resulting.DividendCalculator;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ResultingDeclarationServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2025-01-02T00:00:00Z");

    @Test
    void calculatesDividendAndPublishesThroughSettlementGatewayWhenEnabled() {
        RecordingDividendRepository repository = new RecordingDividendRepository();
        RecordingSettlementEventGateway gateway = new RecordingSettlementEventGateway();
        DividendDeclarationService declarationService = new DividendDeclarationService(
                repository,
                gateway,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
        ResultingDeclarationService service = new ResultingDeclarationService(
                new DividendCalculator(),
                declarationService,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC),
                true
        );

        Optional<DividendRecord> record = service.declareFrom(
                new PoolSnapshotData(
                        "pool-1",
                        "race-1",
                        "WIN",
                        new BigDecimal("9200.00"),
                        new BigDecimal("9200.00"),
                        Map.of(2, new BigDecimal("4000.00")),
                        "CLOSED",
                        FIXED_NOW,
                        1L,
                        "HKD",
                        BigDecimal.ZERO
                ),
                new RaceResultPublishedData(
                        "race-1",
                        List.of(new RaceRunnerResult(1, "2", false)),
                        List.of(),
                        FIXED_NOW,
                        "result-v1"
                )
        );

        assertThat(record).isPresent();
        assertThat(repository.savedRecords).hasSize(1);
        assertThat(gateway.declaredEvents).hasSize(1);
        DividendDeclaredData payload = gateway.declaredEvents.getFirst().payload();
        assertThat(payload.poolId()).isEqualTo("pool-1");
        assertThat(payload.dividends()).containsEntry(2, new BigDecimal("2.00"));
    }

    @Test
    void doesNotPublishWhenCompatibilityPublisherIsDisabled() {
        RecordingDividendRepository repository = new RecordingDividendRepository();
        RecordingSettlementEventGateway gateway = new RecordingSettlementEventGateway();
        ResultingDeclarationService service = new ResultingDeclarationService(
                new DividendCalculator(),
                new DividendDeclarationService(repository, gateway, Clock.fixed(FIXED_NOW, ZoneOffset.UTC)),
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC),
                false
        );

        Optional<DividendRecord> record = service.declareFrom(
                new PoolSnapshotData(
                        "pool-disabled",
                        "race-disabled",
                        "WIN",
                        new BigDecimal("9200.00"),
                        new BigDecimal("9200.00"),
                        Map.of(2, new BigDecimal("4000.00")),
                        "CLOSED",
                        FIXED_NOW,
                        1L,
                        "HKD",
                        BigDecimal.ZERO
                ),
                new RaceResultPublishedData(
                        "race-disabled",
                        List.of(new RaceRunnerResult(1, "2", false)),
                        List.of(),
                        FIXED_NOW,
                        "result-v1"
                )
        );

        assertThat(record).isEmpty();
        assertThat(repository.savedRecords).isEmpty();
        assertThat(gateway.declaredEvents).isEmpty();
    }

    private static final class RecordingDividendRepository implements DividendRepository {

        private final List<DividendRecord> savedRecords = new ArrayList<>();

        @Override
        public void save(DividendRecord record) {
            savedRecords.add(record);
        }
    }

    private static final class RecordingSettlementEventGateway implements SettlementEventGateway {

        private final List<EventEnvelope<DividendDeclaredData>> declaredEvents = new ArrayList<>();

        @Override
        public void publishBetSettled(EventEnvelope<com.zero.common.domain.events.bets.BetSettledData> envelope) {
            // not used in this test
        }

        @Override
        public void publishSettlementCompleted(EventEnvelope<com.zero.common.domain.events.settlement.SettlementCompletedData> envelope) {
            // not used in this test
        }

        @Override
        public void publishDividendDeclared(EventEnvelope<DividendDeclaredData> envelope) {
            declaredEvents.add(envelope);
        }
    }
}
