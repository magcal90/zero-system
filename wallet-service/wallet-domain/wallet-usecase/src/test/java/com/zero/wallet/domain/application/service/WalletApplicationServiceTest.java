package com.zero.wallet.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import com.zero.wallet.domain.core.WalletTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class WalletApplicationServiceTest {

    private static final String WALLET_ID = "wallet-1";
    private static final String ACCOUNT_ID = "acct-1";

    private InMemoryWalletRepository repository;
    private RecordingWalletEventGateway eventGateway;
    private WalletApplicationService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryWalletRepository();
        eventGateway = new RecordingWalletEventGateway();
        service = new WalletApplicationService(repository, eventGateway);
    }

    @Test
    void debitPublishesWalletDebitedEvent() {
        repository.save(Wallet.restore(WALLET_ID, ACCOUNT_ID, "HKD", BigDecimal.valueOf(50), List.of()));

        DebitWalletCommand command = new DebitWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(10),
                "bet-1",
                "BET_STAKE",
                "HKD",
                "corr-1"
        );

        WalletOperationResult result = service.debit(command);

        assertThat(result.walletId()).isEqualTo(WALLET_ID);
        assertThat(result.balance()).isEqualTo(new BigDecimal("40.00"));
        assertThat(eventGateway.debitedEvents.size()).isEqualTo(1);
        EventEnvelope<WalletDebitedData> envelope = eventGateway.debitedEvents.get(0);
        assertThat(envelope.eventType()).isEqualTo("account.wallet.debited.v1");
        assertThat(envelope.payload().referenceId()).isEqualTo("bet-1");
    }

    @Test
    void debitPublishesFailureEventOnInsufficientFunds() {
        repository.save(Wallet.restore(WALLET_ID, ACCOUNT_ID, "HKD", BigDecimal.ZERO, List.of()));

        DebitWalletCommand command = new DebitWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(25),
                "bet-2",
                "BET_STAKE",
                "HKD",
                "corr-2"
        );

        assertThatExceptionOfType(WalletInsufficientFundsException.class).isThrownBy(() -> service.debit(command));

        assertThat(eventGateway.debitedEvents.isEmpty()).isTrue();
        assertThat(eventGateway.debitFailedEvents.size()).isEqualTo(1);
        EventEnvelope<WalletDebitFailedData> failedEnvelope = eventGateway.debitFailedEvents.get(0);
        assertThat(failedEnvelope.eventType()).isEqualTo("account.wallet.debit-failed.v1");
        assertThat(failedEnvelope.payload().reason()).isEqualTo("INSUFFICIENT_FUNDS");
        assertThat(failedEnvelope.payload().referenceId()).isEqualTo("bet-2");
    }

    @Test
    void debitPublishesFailureEventOnAccountMismatch() {
        repository.save(Wallet.restore(WALLET_ID, "acct-other", "HKD", BigDecimal.valueOf(30), List.of()));

        DebitWalletCommand command = new DebitWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.TEN,
                "bet-3",
                "BET_STAKE",
                "HKD",
                "corr-3"
        );

        assertThatExceptionOfType(WalletAccountMismatchException.class).isThrownBy(() -> service.debit(command));

        assertThat(eventGateway.debitedEvents.isEmpty()).isTrue();
        assertThat(eventGateway.debitFailedEvents.size()).isEqualTo(1);
        EventEnvelope<WalletDebitFailedData> failedEnvelope = eventGateway.debitFailedEvents.get(0);
        assertThat(failedEnvelope.eventType()).isEqualTo("account.wallet.debit-failed.v1");
        assertThat(failedEnvelope.payload().reason()).isEqualTo("ACCOUNT_MISMATCH");
    }

    @Test
    void debitPublishesFailureEventOnCurrencyMismatch() {
        repository.save(Wallet.restore(WALLET_ID, ACCOUNT_ID, "USD", BigDecimal.valueOf(30), List.of()));

        DebitWalletCommand command = new DebitWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.TEN,
                "bet-4",
                "BET_STAKE",
                "HKD",
                "corr-4"
        );

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> service.debit(command));

        assertThat(eventGateway.debitedEvents.isEmpty()).isTrue();
        assertThat(eventGateway.debitFailedEvents.size()).isEqualTo(1);
        EventEnvelope<WalletDebitFailedData> failedEnvelope = eventGateway.debitFailedEvents.get(0);
        assertThat(failedEnvelope.eventType()).isEqualTo("account.wallet.debit-failed.v1");
        assertThat(failedEnvelope.payload().reason()).isEqualTo("CURRENCY_MISMATCH");
    }

    @Test
    void debitIsIdempotentForDuplicateReference() {
        repository.save(Wallet.restore(WALLET_ID, ACCOUNT_ID, "HKD", BigDecimal.valueOf(50), List.of()));
        DebitWalletCommand command = new DebitWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(20),
                "bet-dup",
                "BET_STAKE",
                "HKD",
                "corr-dup"
        );

        service.debit(command);
        eventGateway.debitedEvents.clear();

        WalletOperationResult duplicate = service.debit(command);

        assertThat(duplicate.balance()).isEqualTo(new BigDecimal("30.00"));
        assertThat(eventGateway.debitedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.debitFailedEvents.isEmpty()).isTrue();
    }

    @Test
    void debitDuplicateReferenceWithDifferentTypeIsRejected() {
        Wallet wallet = Wallet.restore(
                WALLET_ID,
                ACCOUNT_ID,
                "HKD",
                BigDecimal.valueOf(35),
                List.of(WalletTransaction.refund("shared-debit-ref", BigDecimal.valueOf(5), "REFUND", BigDecimal.valueOf(35)))
        );
        repository.save(wallet);

        DebitWalletCommand command = new DebitWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(5),
                "shared-debit-ref",
                "BET_STAKE",
                "HKD",
                "corr-debit-type-conflict"
        );

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> service.debit(command));
        assertThat(eventGateway.debitedEvents.isEmpty()).isTrue();
        assertThat(eventGateway.debitFailedEvents.isEmpty()).isTrue();
    }

    @Test
    void debitDuplicateReferenceWithDifferentAmountIsRejected() {
        repository.save(Wallet.restore(WALLET_ID, ACCOUNT_ID, "HKD", BigDecimal.valueOf(50), List.of()));
        DebitWalletCommand initial = new DebitWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(20),
                "bet-dup-amount",
                "BET_STAKE",
                "HKD",
                "corr-initial"
        );
        service.debit(initial);
        eventGateway.debitedEvents.clear();

        DebitWalletCommand replayWithDifferentAmount = new DebitWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(25),
                "bet-dup-amount",
                "BET_STAKE",
                "HKD",
                "corr-replay-diff-amount"
        );

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> service.debit(replayWithDifferentAmount));
        assertThat(eventGateway.debitedEvents.isEmpty()).isTrue();
    }

    @Test
    void refundIsIdempotentForDuplicateReference() {
        Wallet wallet = Wallet.restore(WALLET_ID, ACCOUNT_ID, "HKD", BigDecimal.valueOf(10), List.of());
        repository.save(wallet);

        RefundWalletCommand command = new RefundWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(5),
                "bet-refund",
                "SETTLEMENT_REFUND",
                "HKD",
                "corr-refund"
        );

        service.refund(command);
        eventGateway.refundedEvents.clear();

        WalletOperationResult duplicate = service.refund(command);

        assertThat(duplicate.balance()).isEqualTo(new BigDecimal("15.00"));
        assertThat(eventGateway.refundedEvents.size()).isEqualTo(1);
    }

    @Test
    void refundDuplicateReferenceWithDifferentAmountIsRejected() {
        Wallet wallet = Wallet.restore(WALLET_ID, ACCOUNT_ID, "HKD", BigDecimal.valueOf(10), List.of());
        repository.save(wallet);

        RefundWalletCommand initial = new RefundWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(5),
                "bet-refund-dup-amount",
                "SETTLEMENT_REFUND",
                "HKD",
                "corr-refund-initial"
        );
        service.refund(initial);
        eventGateway.refundedEvents.clear();

        RefundWalletCommand replayWithDifferentAmount = new RefundWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(7),
                "bet-refund-dup-amount",
                "SETTLEMENT_REFUND",
                "HKD",
                "corr-refund-replay"
        );

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> service.refund(replayWithDifferentAmount));
        assertThat(eventGateway.refundedEvents.isEmpty()).isTrue();
    }

    @Test
    void creditIsIdempotentForDuplicateReference() {
        repository.save(Wallet.restore(WALLET_ID, ACCOUNT_ID, "HKD", BigDecimal.valueOf(20), List.of()));
        CreditWalletCommand command = new CreditWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(30),
                "credit-dup",
                "SETTLEMENT_PAYOUT",
                "HKD",
                "corr-credit-dup"
        );

        service.credit(command);
        eventGateway.creditedEvents.clear();

        WalletOperationResult duplicate = service.credit(command);

        assertThat(duplicate.balance()).isEqualTo(new BigDecimal("50.00"));
        assertThat(eventGateway.creditedEvents.size()).isEqualTo(1);
        assertThat(eventGateway.debitFailedEvents.isEmpty()).isTrue();
    }

    @Test
    void creditDuplicateReferenceWithDifferentAmountIsRejected() {
        repository.save(Wallet.restore(WALLET_ID, ACCOUNT_ID, "HKD", BigDecimal.valueOf(20), List.of()));

        CreditWalletCommand initial = new CreditWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(30),
                "credit-dup-amount",
                "SETTLEMENT_PAYOUT",
                "HKD",
                "corr-credit-initial"
        );
        service.credit(initial);
        eventGateway.creditedEvents.clear();

        CreditWalletCommand replayWithDifferentAmount = new CreditWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(35),
                "credit-dup-amount",
                "SETTLEMENT_PAYOUT",
                "HKD",
                "corr-credit-replay"
        );

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> service.credit(replayWithDifferentAmount));
        assertThat(eventGateway.creditedEvents.isEmpty()).isTrue();
    }

    @Test
    void creditDuplicateReferenceWithDifferentTypeIsRejected() {
        Wallet wallet = Wallet.restore(
                WALLET_ID,
                ACCOUNT_ID,
                "HKD",
                BigDecimal.valueOf(40),
                List.of(WalletTransaction.debit("credit-type-conflict", BigDecimal.valueOf(5), "BET_STAKE", BigDecimal.valueOf(35)))
        );
        repository.save(wallet);

        CreditWalletCommand command = new CreditWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(5),
                "credit-type-conflict",
                "SETTLEMENT_PAYOUT",
                "HKD",
                "corr-credit-type"
        );

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> service.credit(command));
        assertThat(eventGateway.creditedEvents.isEmpty()).isTrue();
    }

    @Test
    void creditDoesNotPublishDebitFailedOnValidationErrors() {
        repository.save(Wallet.restore(WALLET_ID, "acct-other", "USD", BigDecimal.valueOf(10), List.of()));
        CreditWalletCommand command = new CreditWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(3),
                "credit-err",
                "SETTLEMENT_PAYOUT",
                "HKD",
                "corr-credit-err"
        );

        assertThatExceptionOfType(WalletAccountMismatchException.class).isThrownBy(() -> service.credit(command));
        assertThat(eventGateway.debitFailedEvents.isEmpty()).isTrue();
        assertThat(eventGateway.creditedEvents.isEmpty()).isTrue();
    }

    @Test
    void refundDuplicateReferenceWithDifferentTypeIsRejected() {
        Wallet wallet = Wallet.restore(
                WALLET_ID,
                ACCOUNT_ID,
                "HKD",
                BigDecimal.valueOf(35),
                List.of(WalletTransaction.payout("shared-ref", BigDecimal.valueOf(5), "PAYOUT", BigDecimal.valueOf(35)))
        );
        repository.save(wallet);

        RefundWalletCommand command = new RefundWalletCommand(
                ACCOUNT_ID,
                WALLET_ID,
                BigDecimal.valueOf(5),
                "shared-ref",
                "SETTLEMENT_REFUND",
                "HKD",
                "corr-ref-dup-type"
        );

        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> service.refund(command));
        assertThat(eventGateway.refundedEvents.isEmpty()).isTrue();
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

    private static final class RecordingWalletEventGateway implements WalletEventGateway {

        private final List<EventEnvelope<WalletDebitedData>> debitedEvents = new ArrayList<>();
        private final List<EventEnvelope<WalletCreditedData>> creditedEvents = new ArrayList<>();
        private final List<EventEnvelope<WalletDebitFailedData>> debitFailedEvents = new ArrayList<>();
        private final List<EventEnvelope<WalletRefundedData>> refundedEvents = new ArrayList<>();

        @Override
        public void publishWalletDebited(EventEnvelope<WalletDebitedData> envelope) {
            debitedEvents.add(envelope);
        }

        @Override
        public void publishWalletCredited(EventEnvelope<WalletCreditedData> envelope) {
            creditedEvents.add(envelope);
        }

        @Override
        public void publishWalletRefunded(EventEnvelope<WalletRefundedData> envelope) {
            refundedEvents.add(envelope);
        }

        @Override
        public void publishWalletDebitFailed(EventEnvelope<WalletDebitFailedData> envelope) {
            debitFailedEvents.add(envelope);
        }
    }
}
