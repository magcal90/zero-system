package com.zero.wallet.domain.application.service;

import com.zero.wallet.domain.core.Wallet;

import java.util.Optional;

public interface WalletRepository {

    Optional<Wallet> findByWalletId(String walletId);

    Optional<Wallet> findByAccountId(String accountId);

    void save(Wallet wallet);
}
