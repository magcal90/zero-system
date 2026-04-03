package com.zero.dividend.dataaccess;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.dividend.domain.application.service.DividendRepository;
import com.zero.dividend.domain.core.DividendDeclaration;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaDividendRepository implements DividendRepository {

    private final PoolSnapshotJpaRepository snapshotRepository;
    private final RaceResultJpaRepository raceResultRepository;
    private final DividendDeclarationJpaRepository declarationRepository;

    JpaDividendRepository(PoolSnapshotJpaRepository snapshotRepository,
                          RaceResultJpaRepository raceResultRepository,
                          DividendDeclarationJpaRepository declarationRepository) {
        this.snapshotRepository = snapshotRepository;
        this.raceResultRepository = raceResultRepository;
        this.declarationRepository = declarationRepository;
    }

    @Override
    public void saveSnapshot(PoolSnapshotData snapshot) {
        PoolSnapshotEntity entity = new PoolSnapshotEntity(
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
        );
        snapshotRepository.save(entity);
    }

    @Override
    public List<PoolSnapshotData> findSnapshotsByRaceId(String raceId) {
        return snapshotRepository.findByRaceId(raceId).stream()
                .map(this::toSnapshotData)
                .toList();
    }

    @Override
    public Optional<PoolSnapshotData> findSnapshotByPoolId(String poolId) {
        return snapshotRepository.findById(poolId)
                .map(this::toSnapshotData);
    }

    @Override
    public void deleteSnapshot(String poolId) {
        if (snapshotRepository.existsById(poolId)) {
            snapshotRepository.deleteById(poolId);
        }
    }

    @Override
    public void savePendingResult(RaceResultPublishedData result) {
        RaceResultEntity entity = new RaceResultEntity(
                result.raceId(),
                result.placings(),
                result.scratchedRunners(),
                result.publishedAt(),
                result.ruleVersion()
        );
        raceResultRepository.save(entity);
    }

    @Override
    public Optional<RaceResultPublishedData> findPendingResult(String raceId) {
        return raceResultRepository.findById(raceId)
                .map(this::toRaceResult);
    }

    @Override
    public void deletePendingResult(String raceId) {
        if (raceResultRepository.existsById(raceId)) {
            raceResultRepository.deleteById(raceId);
        }
    }

    @Override
    public void saveDividend(DividendDeclaration declaration) {
        DividendDeclarationEntity entity = new DividendDeclarationEntity(
                declaration.poolId(),
                declaration.raceId(),
                declaration.declaredAt(),
                declaration.dividends(),
                declaration.ruleVersion(),
                declaration.roundingMode(),
                declaration.currency(),
                declaration.carryForwardAmount(),
                declaration.carryForward()
        );
        declarationRepository.save(entity);
    }

    @Override
    public boolean hasDeclaredDividend(String poolId, String raceId) {
        return declarationRepository.existsByPoolIdAndRaceId(poolId, raceId);
    }

    private PoolSnapshotData toSnapshotData(PoolSnapshotEntity entity) {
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

    private RaceResultPublishedData toRaceResult(RaceResultEntity entity) {
        return new RaceResultPublishedData(
                entity.getRaceId(),
                entity.getPlacings(),
                entity.getScratchedRunners(),
                entity.getPublishedAt(),
                entity.getRuleVersion()
        );
    }
}
