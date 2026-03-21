package com.zero.wallet.application.web;

import com.zero.wallet.domain.application.service.WalletRepository;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import com.zero.wallet.domain.core.WalletTransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletRestControllerTest {

    private InMemoryWalletRepository walletRepository;
    private WalletRestController controller;

    @BeforeEach
    void setUp() {
        walletRepository = new InMemoryWalletRepository();
        controller = new WalletRestController(walletRepository);
    }

    @Test
    void getWalletReturnsDetails() {
        Wallet wallet = sampleWallet("wallet-1", "acct-1");
        walletRepository.save(wallet);

        ResponseEntity<WalletDetailsResponse> response = controller.getWallet("wallet-1", "acct-1");

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        WalletDetailsResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.walletId()).isEqualTo("wallet-1");
        assertThat(body.transactions()).hasSize(3);
    }

    @Test
    void getTransactionsAppliesPagination() {
        Wallet wallet = sampleWallet("wallet-2", "acct-2");
        walletRepository.save(wallet);

        ResponseEntity<WalletTransactionsResponse> page1 = controller.getTransactions("wallet-2", "acct-2", 0, 2);
        assertThat(page1.getBody()).isNotNull();
        assertThat(page1.getBody().transactions()).hasSize(2);
        assertThat(page1.getBody().transactions().get(0).referenceId()).isEqualTo("ref-3");
        assertThat(page1.getBody().page().hasNext()).isTrue();

        ResponseEntity<WalletTransactionsResponse> page2 = controller.getTransactions("wallet-2", "acct-2", 1, 2);
        assertThat(page2.getBody()).isNotNull();
        assertThat(page2.getBody().transactions()).hasSize(1);
        assertThat(page2.getBody().page().hasNext()).isFalse();
    }

    @Test
    void getTransactionsRequiresAccountHeader() {
        Wallet wallet = sampleWallet("wallet-3", "acct-3");
        walletRepository.save(wallet);

        assertThatThrownBy(() -> controller.getTransactions("wallet-3", " ", 0, 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("X-Account-Id");
    }

    @Test
    void getAccountTransactionsReturnsDetailsByAccountId() {
        Wallet wallet = sampleWallet("wallet-4", "acct-4");
        walletRepository.save(wallet);

        ResponseEntity<WalletTransactionsResponse> response = controller.getAccountTransactions("acct-4", 0, 2);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().transactions()).hasSize(2);
        assertThat(response.getBody().transactions().get(0).referenceId()).isEqualTo("ref-3");
    }

    private Wallet sampleWallet(String walletId, String accountId) {
        List<WalletTransaction> transactions = List.of(
                WalletTransaction.restore("txn-1", "ref-1", WalletTransactionType.DEBIT, BigDecimal.TEN, "bet", BigDecimal.valueOf(90), Instant.parse("2025-01-01T00:00:00Z")),
                WalletTransaction.restore("txn-2", "ref-2", WalletTransactionType.CREDIT, BigDecimal.valueOf(5), "payout", BigDecimal.valueOf(95), Instant.parse("2025-01-02T00:00:00Z")),
                WalletTransaction.restore("txn-3", "ref-3", WalletTransactionType.CREDIT, BigDecimal.valueOf(4), "bonus", BigDecimal.valueOf(99), Instant.parse("2025-01-03T00:00:00Z"))
        );
        return Wallet.restore(walletId, accountId, "HKD", BigDecimal.valueOf(99), transactions);
    }

    private static final class InMemoryWalletRepository implements WalletRepository {

        private final Map<String, Wallet> storage = new HashMap<>();

        @Override
        public Optional<Wallet> findByWalletId(String walletId) {
            return Optional.ofNullable(storage.get(walletId));
        }

        @Override
        public Optional<Wallet> findByAccountId(String accountId) {
            return storage.values().stream()
                    .filter(wallet -> wallet.accountId().equals(accountId))
                    .findFirst();
        }

        @Override
        public void save(Wallet wallet) {
            storage.put(wallet.walletId(), wallet);
        }
    }
}
