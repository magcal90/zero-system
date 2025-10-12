package com.zero.pool.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

interface PoolLedgerJpaRepository extends JpaRepository<PoolLedgerEntity, String> {
}
