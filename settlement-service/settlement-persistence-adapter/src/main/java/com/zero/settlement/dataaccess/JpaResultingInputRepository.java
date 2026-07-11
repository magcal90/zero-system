package com.zero.settlement.dataaccess;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.settlement.domain.application.service.ResultingInputRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaResultingInputRepository implements ResultingInputRepository {

    private final ResultingPoolSnapshotJpaRepository snapshotRepository;
    private final ResultingRaceResultJpaRepository resultRepository;
    private final ResultingDividendDeclarationJpaRepository declarationRepository;

    JpaResultingInputRepository(ResultingPoolSnapshotJpaRepository snapshotRepository,
                                ResultingRaceResultJpaRepository resultRepository,
                                ResultingDividendDeclarationJpaRepository declarationRepository) {
        this.snapshotRepository = snapshotRepository;
        this.resultRepository = resultRepository;
        this.declarationRepository = declarationRepository;
    }

    @Override
    public void saveSnapshot(PoolSnapshotData snapshot) {
        snapshotRepository.save(new ResultingPoolSnapshotEntity(
                snapshot.poolId(),
                snapshot.raceId(),
                snapshot.poolType(),
                snapshot.grossTotal(),
                snapshot.netTotal(),
                snapshot.selectionTotals(),
                snapshot.state(),
                snapshot.snapshotAt(),
                snapshot.totalBets(),
                snapshot.currency(),
                snapshot.commissionRate()
        ));
    }

    @Override
    public void saveRaceResult(RaceResultPublishedData result) {
        resultRepository.save(new ResultingRaceResultEntity(
                result.raceId(),
                result.placings(),
                result.scratchedRunners(),
                result.publishedAt(),
                result.ruleVersion()
        ));
    }

    @Override
    public Optional<RaceResultPublishedData> findRaceResult(String raceId) {
        return resultRepository.findById(raceId).map(this::toRaceResult);
    }

    @Override
    public List<PoolSnapshotData> findSnapshotsByRaceId(String raceId) {
        return snapshotRepository.findByRaceIdOrderByPoolIdAsc(raceId).stream()
                .map(this::toSnapshot)
                .toList();
    }

    @Override
    public boolean hasDeclaredDividend(String poolId, String raceId) {
        return declarationRepository.existsById(ResultingDividendDeclarationEntity.key(poolId, raceId));
    }

    @Override
    public void markDividendDeclared(String poolId, String raceId) {
        declarationRepository.save(new ResultingDividendDeclarationEntity(poolId, raceId));
    }

    private PoolSnapshotData toSnapshot(ResultingPoolSnapshotEntity entity) {
        return new PoolSnapshotData(
                entity.getPoolId(),
                entity.getRaceId(),
                entity.getPoolType(),
                entity.getGrossTotal(),
                entity.getNetTotal(),
                entity.getSelectionTotals(),
                entity.getState(),
                entity.getSnapshotAt(),
                entity.getTotalBets(),
                entity.getCurrency(),
                entity.getCommissionRate()
        );
    }

    private RaceResultPublishedData toRaceResult(ResultingRaceResultEntity entity) {
        return new RaceResultPublishedData(
                entity.getRaceId(),
                entity.getPlacings(),
                entity.getScratchedRunners(),
                entity.getPublishedAt(),
                entity.getRuleVersion()
        );
    }
}
