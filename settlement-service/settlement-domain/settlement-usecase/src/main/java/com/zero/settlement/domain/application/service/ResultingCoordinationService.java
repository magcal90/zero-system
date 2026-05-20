package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;

import java.util.Objects;

/**
 * Coordinates Settlement-owned resulting inputs.
 */
public class ResultingCoordinationService {

    private final ResultingInputRepository inputRepository;
    private final ResultingDeclarationService declarationService;

    public ResultingCoordinationService(ResultingInputRepository inputRepository,
                                        ResultingDeclarationService declarationService) {
        this.inputRepository = Objects.requireNonNull(inputRepository, "inputRepository");
        this.declarationService = Objects.requireNonNull(declarationService, "declarationService");
    }

    public void storeSnapshot(PoolSnapshotData snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        inputRepository.saveSnapshot(snapshot);
        inputRepository.findRaceResult(snapshot.raceId())
                .ifPresent(result -> declareIfReady(snapshot, result));
    }

    public void storeRaceResult(RaceResultPublishedData result) {
        Objects.requireNonNull(result, "result");
        inputRepository.saveRaceResult(result);
        inputRepository.findSnapshotsByRaceId(result.raceId())
                .forEach(snapshot -> declareIfReady(snapshot, result));
    }

    private void declareIfReady(PoolSnapshotData snapshot, RaceResultPublishedData result) {
        if (inputRepository.hasDeclaredDividend(snapshot.poolId(), snapshot.raceId())) {
            return;
        }
        declarationService.declareFrom(snapshot, result)
                .ifPresent(ignored -> inputRepository.markDividendDeclared(snapshot.poolId(), snapshot.raceId()));
    }
}
