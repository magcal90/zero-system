package com.zero.dividend.dataaccess;

import com.zero.dividend.domain.application.service.DividendReadPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
class JpaDividendReadAdapter implements DividendReadPort {

    private final DividendDeclarationJpaRepository declarationRepository;
    private final PoolSnapshotJpaRepository snapshotRepository;

    JpaDividendReadAdapter(DividendDeclarationJpaRepository declarationRepository,
                           PoolSnapshotJpaRepository snapshotRepository) {
        this.declarationRepository = declarationRepository;
        this.snapshotRepository = snapshotRepository;
    }

    @Override
    public List<DeclaredDividendView> findDeclaredDividendsByRaceId(String raceId) {
        List<DividendDeclarationEntity> entities = declarationRepository.findByRaceIdOrderByDeclaredAtDesc(raceId);
        Map<String, PoolSnapshotEntity> snapshotsByPoolId = snapshotRepository.findAllById(
                        entities.stream().map(DividendDeclarationEntity::getPoolId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(PoolSnapshotEntity::getPoolId, Function.identity(), (left, right) -> left));

        return entities.stream()
                .map(entity -> toView(entity, snapshotsByPoolId.get(entity.getPoolId())))
                .toList();
    }

    private DeclaredDividendView toView(DividendDeclarationEntity entity, PoolSnapshotEntity snapshot) {
        return new DeclaredDividendView(
                entity.getPoolId(),
                entity.getRaceId(),
                snapshot == null ? null : snapshot.getPoolType(),
                entity.getDeclaredAt(),
                entity.getDividends(),
                entity.getRuleVersion(),
                entity.getRoundingMode(),
                entity.getCurrency()
        );
    }
}
