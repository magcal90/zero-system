package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.DividendRepository;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
class JpaDividendRepository implements DividendRepository {

    private final DeclaredDividendJpaRepository repository;

    JpaDividendRepository(DeclaredDividendJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(DividendRecord record) {
        repository.save(new DeclaredDividendEntity(
                record.dividendId(),
                record.poolId(),
                record.raceId(),
                record.poolType(),
                record.declaredAt(),
                record.dividends(),
                record.ruleVersion(),
                record.roundingMode(),
                record.currency(),
                record.carryForwardAmount(),
                record.carryForward(),
                record.resultRows(),
                record.poolOutcome()
        ));
    }

    @Override
    public List<DividendRecord> findByRaceId(String raceId) {
        return repository.findByRaceIdOrderByDeclaredAtAsc(raceId).stream()
                .map(this::toDomain)
                .toList();
    }

    private DividendRecord toDomain(DeclaredDividendEntity entity) {
        return new DividendRecord(
                entity.getDividendId(),
                entity.getPoolId(),
                entity.getRaceId(),
                entity.getDeclaredAt(),
                entity.getDividends(),
                entity.getRuleVersion(),
                entity.getRoundingMode(),
                entity.getCurrency(),
                entity.getCarryForwardAmount(),
                entity.isCarryForward(),
                entity.getResultRows(),
                entity.getPoolOutcome(),
                entity.getPoolType()
        );
    }
}
