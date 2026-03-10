package com.zero.wallet.domain.application.service;

import com.zero.wallet.domain.application.service.model.WalletReceivable;

import java.util.List;
import java.util.Optional;

public interface WalletReceivableRepository {

    Optional<WalletReceivable> findByIdentity(String walletId,
                                              String betId,
                                              String poolId,
                                              int fromDividendVersion,
                                              int toDividendVersion);

    List<WalletReceivable> findActiveByWalletIdOrderByCreatedAtAsc(String walletId);

    void save(WalletReceivable receivable);
}

