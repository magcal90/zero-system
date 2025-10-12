package com.zero.dividend.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.dividend.domain.core.DividendCalculator;
import com.zero.dividend.domain.core.DividendDeclaration;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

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
            repository.deletePendingResult(result.raceId());
            declareDividends(snapshot, result);
        });
    }

    public void handleRaceResult(RaceResultPublishedData result) {
        List<PoolSnapshotData> snapshots = repository.findSnapshotsByRaceId(result.raceId());
        if (snapshots.isEmpty()) {
            repository.savePendingResult(result);
            return;
        }
        snapshots.forEach(snapshot -> declareDividends(snapshot, result));
    }

    private void declareDividends(PoolSnapshotData snapshot, RaceResultPublishedData result) {
        List<Integer> winningSelections = extractWinningSelections(result.placings());
        Instant declaredAt = Instant.now(clock);

        DividendDeclaration declaration = calculator.declare(
                snapshot.poolId(),
                snapshot.raceId(),
                snapshot.netTotal(),
                snapshot.selectionTotals(),
                winningSelections,
                declaredAt,
                result.ruleVersion(),
                snapshot.currency()
        );

        repository.saveDividend(declaration);
        repository.deleteSnapshot(snapshot.poolId());

        DividendDeclaredData payload = new DividendDeclaredData(
                declaration.poolId(),
                declaration.raceId(),
                declaration.declaredAt(),
                declaration.dividends(),
                declaration.ruleVersion(),
                declaration.roundingMode(),
                declaration.currency()
        );

        EventEnvelope<DividendDeclaredData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_DIVIDEND_DECLARED,
                "v1",
                declaredAt,
                declaration.poolId(),
                "dividend-service",
                payload
        );

        eventGateway.publishDividendDeclared(envelope);
    }

    private List<Integer> extractWinningSelections(List<RaceRunnerResult> placings) {
        return Optional.ofNullable(placings)
                .orElse(List.of())
                .stream()
                .filter(placing -> placing.position() != null && placing.position() == 1)
                .map(RaceRunnerResult::runnerNumber)
                .map(this::toInteger)
                .flatMap(Optional::stream)
                .collect(Collectors.toList());
    }

    private Optional<Integer> toInteger(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(value));
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }
}
