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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        assertEquals(WALLET_ID, result.walletId());
        assertEquals(new BigDecimal("40.00"), result.balance());
        assertEquals(1, eventGateway.debitedEvents.size());
        EventEnvelope<WalletDebitedData> envelope = eventGateway.debitedEvents.get(0);
        assertEquals("account.wallet.debited.v1", envelope.eventType());
        assertEquals("bet-1", envelope.payload().referenceId());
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

        assertThrows(WalletInsufficientFundsException.class, () -> service.debit(command));

        assertTrue(eventGateway.debitedEvents.isEmpty());
        assertEquals(1, eventGateway.debitFailedEvents.size());
        EventEnvelope<WalletDebitFailedData> failedEnvelope = eventGateway.debitFailedEvents.get(0);
        assertEquals("account.wallet.debit-failed.v1", failedEnvelope.eventType());
        assertEquals("INSUFFICIENT_FUNDS", failedEnvelope.payload().reason());
        assertEquals("bet-2", failedEnvelope.payload().referenceId());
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

        assertThrows(WalletAccountMismatchException.class, () -> service.debit(command));

        assertTrue(eventGateway.debitedEvents.isEmpty());
        assertEquals(1, eventGateway.debitFailedEvents.size());
        EventEnvelope<WalletDebitFailedData> failedEnvelope = eventGateway.debitFailedEvents.get(0);
        assertEquals("account.wallet.debit-failed.v1", failedEnvelope.eventType());
        assertEquals("ACCOUNT_MISMATCH", failedEnvelope.payload().reason());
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

        assertThrows(IllegalArgumentException.class, () -> service.debit(command));

        assertTrue(eventGateway.debitedEvents.isEmpty());
        assertEquals(1, eventGateway.debitFailedEvents.size());
        EventEnvelope<WalletDebitFailedData> failedEnvelope = eventGateway.debitFailedEvents.get(0);
        assertEquals("account.wallet.debit-failed.v1", failedEnvelope.eventType());
        assertEquals("CURRENCY_MISMATCH", failedEnvelope.payload().reason());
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

        assertEquals(new BigDecimal("30.00"), duplicate.balance());
        assertEquals(1, eventGateway.debitedEvents.size());
        assertTrue(eventGateway.debitFailedEvents.isEmpty());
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

        assertThrows(IllegalArgumentException.class, () -> service.debit(command));
        assertTrue(eventGateway.debitedEvents.isEmpty());
        assertTrue(eventGateway.debitFailedEvents.isEmpty());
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

        assertThrows(IllegalArgumentException.class, () -> service.debit(replayWithDifferentAmount));
        assertTrue(eventGateway.debitedEvents.isEmpty());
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

        assertEquals(new BigDecimal("15.00"), duplicate.balance());
        assertEquals(1, eventGateway.refundedEvents.size());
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

        assertThrows(IllegalArgumentException.class, () -> service.refund(replayWithDifferentAmount));
        assertTrue(eventGateway.refundedEvents.isEmpty());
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

        assertEquals(new BigDecimal("50.00"), duplicate.balance());
        assertEquals(1, eventGateway.creditedEvents.size());
        assertTrue(eventGateway.debitFailedEvents.isEmpty());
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

        assertThrows(IllegalArgumentException.class, () -> service.credit(replayWithDifferentAmount));
        assertTrue(eventGateway.creditedEvents.isEmpty());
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

        assertThrows(IllegalArgumentException.class, () -> service.credit(command));
        assertTrue(eventGateway.creditedEvents.isEmpty());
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

        assertThrows(WalletAccountMismatchException.class, () -> service.credit(command));
        assertTrue(eventGateway.debitFailedEvents.isEmpty());
        assertTrue(eventGateway.creditedEvents.isEmpty());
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

        assertThrows(IllegalArgumentException.class, () -> service.refund(command));
        assertTrue(eventGateway.refundedEvents.isEmpty());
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
