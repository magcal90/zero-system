package com.zero.wallet.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface WalletSpringDataRepository extends JpaRepository<WalletEntity, String> {

    Optional<WalletEntity> findByWalletId(String walletId);

    Optional<WalletEntity> findByAccountId(String accountId);
}
