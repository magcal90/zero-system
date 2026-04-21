package com.zero.wallet.dataaccess;

import com.zero.wallet.domain.core.Wallet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({JpaWalletRepository.class, JpaWalletRepositoryTest.Config.class})
class JpaWalletRepositoryTest {

    @Autowired
    private JpaWalletRepository repository;

    @Test
    void savesAndFindsWalletByWalletIdAndAccountId() {
        Wallet wallet = Wallet.createNew("wallet-1", "acct-1", "HKD")
                .credit(new BigDecimal("20.00"), "seed-1", "seed")
                .debit(new BigDecimal("5.00"), "bet-1", "bet");

        repository.save(wallet);

        Wallet byWalletId = repository.findByWalletId("wallet-1").orElseThrow();
        Wallet byAccountId = repository.findByAccountId("acct-1").orElseThrow();

        assertThat(byWalletId.balance()).isEqualByComparingTo("15.00");
        assertThat(byAccountId.transactions()).hasSize(2);
        assertThat(repository.findByWalletId("missing")).isEmpty();
        assertThat(repository.findByAccountId("missing")).isEmpty();
    }

    @org.springframework.boot.SpringBootConfiguration
    @org.springframework.boot.autoconfigure.EnableAutoConfiguration
    @org.springframework.boot.persistence.autoconfigure.EntityScan(basePackageClasses = WalletEntity.class)
    static class Config {
    }
}
