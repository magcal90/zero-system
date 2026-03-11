package com.zero.wallet.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

interface ReceivableSpringDataRepository extends JpaRepository<ReceivableEntity, String> {

    Optional<ReceivableEntity> findByWalletIdAndBetIdAndPoolIdAndFromDividendVersionAndToDividendVersion(
            String walletId,
            String betId,
            String poolId,
            int fromDividendVersion,
            int toDividendVersion
    );

    List<ReceivableEntity> findByWalletIdAndStatusOrderByCreatedAtAsc(String walletId, String status);
}

