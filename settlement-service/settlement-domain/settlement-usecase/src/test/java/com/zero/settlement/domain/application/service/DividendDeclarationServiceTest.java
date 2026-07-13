package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.settlement.domain.application.service.model.DeclareDividendCommand;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DividendDeclarationServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2025-01-01T12:00:00Z");

    private RecordingDividendRepository repository;
    private RecordingSettlementEventGateway gateway;
    private DividendDeclarationService service;

    @BeforeEach
    void setUp() {
        repository = new RecordingDividendRepository();
        gateway = new RecordingSettlementEventGateway();
        service = new DividendDeclarationService(repository, gateway, Clock.fixed(FIXED_NOW, ZoneOffset.UTC));
    }

    @Test
    void declaresDividendAndPublishesEvent() {
        DeclareDividendCommand command = new DeclareDividendCommand(
                "pool-1",
                "race-1",
                Map.of(1, new BigDecimal("12.30")),
                "win-1.0.0",
                "TRUNCATE",
                "HKD",
                BigDecimal.ZERO,
                false,
                null
        );

        service.declare(command);

        assertThat(repository.savedRecords).hasSize(1);
        DividendRecord record = repository.savedRecords.getFirst();
        assertThat(record.poolId()).isEqualTo("pool-1");
        assertThat(record.declaredAt()).isEqualTo(FIXED_NOW);
        assertThat(gateway.declaredEvents).hasSize(1);
        EventEnvelope<DividendDeclaredData> envelope = gateway.declaredEvents.getFirst();
        assertThat(envelope.payload().poolId()).isEqualTo("pool-1");
        assertThat(envelope.payload().dividends().get(1)).isEqualByComparingTo("12.30");
        assertThat(envelope.payload().resultVersion()).isEqualTo(1);
        assertThat(envelope.payload().dividendVersion()).isEqualTo(1);
        assertThat(envelope.payload().previousDividendVersion()).isZero();
        assertThat(gateway.carryForwardEvents).isEmpty();
    }

    @Test
    void carryForwardDeclarationPublishesCarryForwardEventForActiveJackpotProduct() {
        DeclareDividendCommand command = new DeclareDividendCommand(
                "pool-tce",
                "race-1",
                Map.of(),
                "local-1.0.0",
                "TRUNCATE",
                "HKD",
                new BigDecimal("1050.00"),
                true,
                FIXED_NOW,
                List.of(),
                "CARRY_FORWARD",
                "TCE"
        );

        DividendRecord record = service.declare(command);

        assertThat(record.poolType()).isEqualTo("TCE");
        assertThat(gateway.carryForwardEvents).hasSize(1);
        CarryForwardDividendDeclaredData payload = gateway.carryForwardEvents.getFirst().payload();
        assertThat(payload.sourceDividendDeclarationId()).isEqualTo(record.dividendId());
        assertThat(payload.sourceRaceId()).isEqualTo("race-1");
        assertThat(payload.poolType()).isEqualTo("TIERCE");
        assertThat(payload.carryForwardAmount()).isEqualByComparingTo("1050.00");
    }

    @Test
    void doesNotPublishCarryForwardEventForNonCarryForwardOrDeferredProducts() {
        service.declare(new DeclareDividendCommand(
                "pool-payable",
                "race-1",
                Map.of(1, BigDecimal.TEN),
                "local-1.0.0",
                "TRUNCATE",
                "HKD",
                BigDecimal.ZERO,
                false,
                FIXED_NOW,
                List.of(),
                "PAYABLE",
                "TCE"
        ));
        service.declare(new DeclareDividendCommand(
                "pool-zero",
                "race-1",
                Map.of(),
                "local-1.0.0",
                "TRUNCATE",
                "HKD",
                BigDecimal.ZERO,
                true,
                FIXED_NOW,
                List.of(),
                "CARRY_FORWARD",
                "TCE"
        ));
        service.declare(new DeclareDividendCommand(
                "pool-qdo",
                "race-1",
                Map.of(),
                "local-1.0.0",
                "TRUNCATE",
                "HKD",
                BigDecimal.TEN,
                true,
                FIXED_NOW,
                List.of(),
                "CARRY_FORWARD",
                "QDO"
        ));

        assertThat(gateway.carryForwardEvents).isEmpty();
    }

    @Test
    void persistenceFailureDoesNotPublishCarryForwardEvent() {
        RecordingSettlementEventGateway gateway = new RecordingSettlementEventGateway();
        DividendDeclarationService service = new DividendDeclarationService(
                record -> {
                    throw new IllegalStateException("database unavailable");
                },
                gateway,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> service.declare(new DeclareDividendCommand(
                "pool-tce",
                "race-1",
                Map.of(),
                "local-1.0.0",
                "TRUNCATE",
                "HKD",
                BigDecimal.TEN,
                true,
                FIXED_NOW,
                List.of(),
                "CARRY_FORWARD",
                "TCE"
        ))).isInstanceOf(IllegalStateException.class);

        assertThat(gateway.declaredEvents).isEmpty();
        assertThat(gateway.carryForwardEvents).isEmpty();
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
        private final List<EventEnvelope<CarryForwardDividendDeclaredData>> carryForwardEvents = new ArrayList<>();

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

        @Override
        public void publishCarryForwardDividendDeclared(EventEnvelope<CarryForwardDividendDeclaredData> envelope) {
            carryForwardEvents.add(envelope);
        }
    }
}
