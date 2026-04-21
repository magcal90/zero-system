package com.zero.wallet.domain.core;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class WalletTest {

    @Test
    void rejectsDuplicateReferenceAcrossDebitAndCreditFlows() {
        Wallet wallet = Wallet.createNew("wallet-1", "acct-1", "HKD")
                .credit(BigDecimal.TEN, "ref-1", "seed");

        assertThatExceptionOfType(WalletDuplicateReferenceException.class)
                .isThrownBy(() -> wallet.debit(BigDecimal.ONE, "ref-1", "bet"));
    }

    @Test
    void keepsBalanceScaleAtTwoDecimals() {
        Wallet wallet = Wallet.createNew("wallet-1", "acct-1", "HKD")
                .credit(new BigDecimal("10.5"), "ref-1", "seed")
                .debit(new BigDecimal("1.25"), "ref-2", "bet");

        assertThat(wallet.balance()).isEqualByComparingTo("9.25");
        assertThat(wallet.balance().scale()).isEqualTo(2);
    }
}
