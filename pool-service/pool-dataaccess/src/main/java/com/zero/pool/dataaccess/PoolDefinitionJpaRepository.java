package com.zero.pool.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


interface PoolDefinitionJpaRepository extends JpaRepository<PoolDefinitionEntity, String> {

    List<PoolDefinitionEntity> findByRaceId(String raceId);
}
