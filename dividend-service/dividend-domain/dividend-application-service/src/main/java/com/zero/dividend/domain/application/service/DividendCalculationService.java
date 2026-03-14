package com.zero.dividend.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.dividend.domain.core.DividendCalculator;
import com.zero.dividend.domain.core.DividendCalculator.DividendContext;
import com.zero.dividend.domain.core.DividendDeclaration;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service orchestrating dividend declarations from pool snapshots and race results.
 */
public class DividendCalculationService {

    private static final String EVENT_TYPE_DIVIDEND_DECLARED = "betting.dividend.declared.v1";

    private final DividendRepository repository;
    private final DividendEventGateway eventGateway;
    private final DividendCalculator calculator;
    private final Clock clock;

    public DividendCalculationService(DividendRepository repository,
                                      DividendEventGateway eventGateway,
                                      DividendCalculator calculator,
                                      Clock clock) {
        this.repository = repository;
        this.eventGateway = eventGateway;
        this.calculator = calculator;
        this.clock = clock;
    }

    public DividendCalculationService(DividendRepository repository,
                                      DividendEventGateway eventGateway) {
        this(repository, eventGateway, new DividendCalculator(), Clock.systemUTC());
    }

    public void storeSnapshot(PoolSnapshotData snapshot) {
        repository.saveSnapshot(snapshot);

        repository.findPendingResult(snapshot.raceId()).ifPresent(result -> {
            declareDividends(snapshot, result, null);
        });
    }

    public void storeSnapshot(EventEnvelope<PoolSnapshotData> envelope) {
        repository.saveSnapshot(envelope.payload());

        repository.findPendingResult(envelope.payload().raceId()).ifPresent(result -> {
            declareDividends(envelope.payload(), result, envelope.eventId());
        });
    }

    public void handleRaceResult(RaceResultPublishedData result) {
        repository.savePendingResult(result);
        List<PoolSnapshotData> snapshots = repository.findSnapshotsByRaceId(result.raceId());
        if (snapshots.isEmpty()) {
            return;
        }
        snapshots.forEach(snapshot -> declareDividends(snapshot, result, null));
    }

    public void handleRaceResult(EventEnvelope<RaceResultPublishedData> envelope) {
        RaceResultPublishedData result = envelope.payload();
        repository.savePendingResult(result);
        List<PoolSnapshotData> snapshots = repository.findSnapshotsByRaceId(result.raceId());
        if (snapshots.isEmpty()) {
            return;
        }
        snapshots.forEach(snapshot -> declareDividends(snapshot, result, envelope.eventId()));
    }

    private void declareDividends(PoolSnapshotData snapshot, RaceResultPublishedData result, String causationId) {
        if (repository.hasDeclaredDividend(snapshot.poolId(), snapshot.raceId())) {
            repository.deleteSnapshot(snapshot.poolId());
            return;
        }

        Instant declaredAt = Instant.now(clock);

        DividendContext context = new DividendContext(
                snapshot.poolId(),
                snapshot.raceId(),
                snapshot.poolType(),
                snapshot.grossTotal(),
                snapshot.netTotal(),
                snapshot.selectionTotals(),
                result.placings(),
                declaredAt,
                result.ruleVersion(),
                snapshot.currency()
        );

        DividendDeclaration declaration = calculator.declare(context);

        repository.saveDividend(declaration);
        repository.deleteSnapshot(snapshot.poolId());

        DividendDeclaredData payload = new DividendDeclaredData(
                declaration.poolId(),
                declaration.raceId(),
                declaration.declaredAt(),
                declaration.dividends(),
                declaration.ruleVersion(),
                declaration.roundingMode(),
                declaration.currency(),
                declaration.carryForwardAmount(),
                declaration.carryForward(),
                1,
                1,
                0
        );

        EventEnvelope.Builder<DividendDeclaredData> envelopeBuilder = EventEnvelope.builder(
                UUID.randomUUID().toString(),
                EVENT_TYPE_DIVIDEND_DECLARED,
                "v1",
                declaredAt,
                "dividend-service",
                payload
        ).correlationId(declaration.poolId())
                .producedAt(declaredAt)
                .partitionKey(declaration.poolId());
        if (causationId != null && !causationId.isBlank()) {
            envelopeBuilder.causationId(causationId);
        }

        eventGateway.publishDividendDeclared(envelopeBuilder.build());
    }
}
