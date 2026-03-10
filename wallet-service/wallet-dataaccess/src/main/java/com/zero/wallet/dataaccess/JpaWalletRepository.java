package com.zero.wallet.dataaccess;

import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import com.zero.wallet.domain.core.WalletTransactionType;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Repository
class JpaWalletRepository implements WalletRepository {

    private final WalletSpringDataRepository springDataRepository;

    JpaWalletRepository(WalletSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Optional<Wallet> findByWalletId(String walletId) {
        return springDataRepository.findByWalletId(walletId)
                .map(this::toDomain);
    }

    @Override
    public Optional<Wallet> findByAccountId(String accountId) {
        return springDataRepository.findByAccountId(accountId)
                .map(this::toDomain);
    }

    @Override
    public void save(Wallet wallet) {
        WalletEntity entity = springDataRepository.findByWalletId(wallet.walletId())
                .orElseGet(() -> new WalletEntity(wallet.walletId(), wallet.accountId(), wallet.currency(), wallet.balance()));
        entity.setBalance(wallet.balance());
        entity.getTransactions().clear();
        for (WalletTransaction txn : wallet.transactions()) {
            entity.getTransactions().add(toEntity(txn, entity));
        }
        springDataRepository.save(entity);
    }

    private Wallet toDomain(WalletEntity entity) {
        List<WalletTransaction> transactions = entity.getTransactions().stream()
                .sorted(Comparator.comparing(WalletTransactionEntity::getOccurredAt))
                .map(this::toDomain)
                .toList();
        return Wallet.restore(
                entity.getWalletId(),
                entity.getAccountId(),
                entity.getCurrency(),
                entity.getBalance(),
                transactions
        );
    }

    private WalletTransaction toDomain(WalletTransactionEntity entity) {
        return WalletTransaction.restore(
                entity.getTransactionId(),
                entity.getReferenceId(),
                entity.getType(),
                entity.getAmount(),
                entity.getReason(),
                entity.getBalanceAfter(),
                entity.getOccurredAt()
        );
    }

    private WalletTransactionEntity toEntity(WalletTransaction txn, WalletEntity walletEntity) {
        return new WalletTransactionEntity(
                txn.transactionId(),
                walletEntity,
                txn.type(),
                txn.amount(),
                txn.balanceAfter(),
                txn.referenceId(),
                txn.reason(),
                txn.occurredAt()
        );
    }
}
