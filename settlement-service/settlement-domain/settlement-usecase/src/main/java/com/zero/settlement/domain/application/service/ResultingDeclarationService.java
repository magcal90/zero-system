package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.settlement.domain.core.resulting.DividendCalculator;
import com.zero.settlement.domain.core.resulting.DividendDeclaration;
import com.zero.settlement.domain.application.service.model.DeclareDividendCommand;
import com.zero.settlement.domain.application.service.model.DividendRecord;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Settlement-owned resulting application service.
 *
 * <p>This is the first migration step from standalone Dividend into Settlement:
 * Settlement can calculate and publish DividendDeclared through its own outbox
 * path, while runtime wiring can keep the standalone Dividend publisher active
 * until the cutover proof is ready.</p>
 */
public class ResultingDeclarationService {

    private final DividendCalculator calculator;
    private final DividendDeclarationService declarationService;
    private final Clock clock;
    private final boolean publisherEnabled;

    public ResultingDeclarationService(DividendCalculator calculator,
                                       DividendDeclarationService declarationService,
                                       Clock clock,
                                       boolean publisherEnabled) {
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.declarationService = Objects.requireNonNull(declarationService, "declarationService");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.publisherEnabled = publisherEnabled;
    }

    public Optional<DividendRecord> declareFrom(PoolSnapshotData snapshot, RaceResultPublishedData result) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(result, "result");
        if (!publisherEnabled) {
            return Optional.empty();
        }

        Instant declaredAt = clock.instant();
        DividendDeclaration declaration = calculator.declare(new DividendCalculator.DividendContext(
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
        ));

        return Optional.of(declarationService.declare(new DeclareDividendCommand(
                declaration.poolId(),
                declaration.raceId(),
                declaration.dividends(),
                declaration.ruleVersion(),
                declaration.roundingMode(),
                declaration.currency(),
                declaration.carryForwardAmount(),
                declaration.carryForward(),
                declaration.declaredAt(),
                declaration.resultRows(),
                declaration.poolOutcome(),
                snapshot.poolType()
        )));
    }
}
