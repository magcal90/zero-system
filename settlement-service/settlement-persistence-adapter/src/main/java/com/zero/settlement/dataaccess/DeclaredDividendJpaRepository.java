package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface DeclaredDividendJpaRepository extends JpaRepository<DeclaredDividendEntity, String> {

    List<DeclaredDividendEntity> findByRaceIdOrderByDeclaredAtAsc(String raceId);
}
