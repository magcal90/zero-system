package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface BetJpaRepository extends JpaRepository<BetEntity, String> {

    List<BetEntity> findByPoolId(String poolId);
}
