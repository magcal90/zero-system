package com.zero.dividend.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

interface DividendDeclarationJpaRepository extends JpaRepository<DividendDeclarationEntity, Long> {

    boolean existsByPoolIdAndRaceId(String poolId, String raceId);

    java.util.List<DividendDeclarationEntity> findByRaceIdOrderByDeclaredAtDesc(String raceId);
}
