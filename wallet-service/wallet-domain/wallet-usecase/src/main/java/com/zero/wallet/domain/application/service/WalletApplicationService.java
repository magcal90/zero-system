package com.zero.wallet.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletDuplicateReferenceException;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import com.zero.wallet.domain.core.WalletTransaction;
import com.zero.wallet.domain.core.WalletTransactionType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class WalletApplicationService {

    private static final String EVENT_VERSION = "v1";
    private static final String SOURCE = "wallet-service";

    private static final String REASON_ACCOUNT_MISMATCH = "ACCOUNT_MISMATCH";
    private static final String REASON_CURRENCY_MISMATCH = "CURRENCY_MISMATCH";
    private static final String REASON_INSUFFICIENT_FUNDS = "INSUFFICIENT_FUNDS";
    private static final String REASON_WALLET_NOT_FOUND = "WALLET_NOT_FOUND";

    private final WalletRepository walletRepository;
    private final WalletEventGateway eventGateway;
    private final WalletMetricsRecorder metrics;

    public WalletApplicationService(WalletRepository walletRepository,
                                    WalletEventGateway eventGateway) {
        this(walletRepository, eventGateway, WalletMetricsRecorder.NOOP);
    }

    @Autowired
    public WalletApplicationService(WalletRepository walletRepository,
                                    WalletEventGateway eventGateway,
                                    WalletMetricsRecorder metricsRecorder) {
        this.walletRepository = walletRepository;
        this.eventGateway = eventGateway;
        this.metrics = metricsRecorder == null ? WalletMetricsRecorder.NOOP : metricsRecorder;
    }

    @Transactional
    public WalletOperationResult debit(DebitWalletCommand command) {
        long start = System.nanoTime();
        Wallet wallet;
        try {
            wallet = loadWallet(command.walletId());
        } catch (WalletNotFoundException ex) {
            publishDebitFailedEvent(command.walletId(), command.amount(), command.referenceId(), command.correlationId(), REASON_WALLET_NOT_FOUND);
            metrics.recordDebitFailure(command.walletId(), command.amount(), REASON_WALLET_NOT_FOUND, System.nanoTime() - start);
            throw ex;
        }

        try {
            verifyAccountOwnership(wallet, command.accountId());
        } catch (WalletAccountMismatchException ex) {
            publishDebitFailedEvent(wallet.walletId(), command.amount(), command.referenceId(), command.correlationId(), REASON_ACCOUNT_MISMATCH);
            metrics.recordDebitFailure(wallet.walletId(), command.amount(), REASON_ACCOUNT_MISMATCH, System.nanoTime() - start);
            throw ex;
        }
        try {
            ensureCurrencyMatches(wallet, command.currency());
        } catch (IllegalArgumentException ex) {
            publishDebitFailedEvent(wallet.walletId(), command.amount(), command.referenceId(), command.correlationId(), REASON_CURRENCY_MISMATCH);
            metrics.recordDebitFailure(wallet.walletId(), command.amount(), REASON_CURRENCY_MISMATCH, System.nanoTime() - start);
            throw ex;
        }

        Optional<WalletTransaction> duplicate = findTransaction(wallet, command.referenceId());
        if (duplicate.isPresent()) {
            WalletTransaction txn = duplicate.get();
            assertDuplicateMatches(command.referenceId(), WalletTransactionType.DEBIT, command.amount(), txn);
            publishDebitedEvent(wallet, txn, command.correlationId());
            metrics.recordDebitDuplicate(wallet.walletId(), command.referenceId());
            metrics.recordDebitSuccess(wallet.walletId(), txn.amount(), System.nanoTime() - start);
            return new WalletOperationResult(wallet.walletId(), wallet.balance(), command.correlationId());
        }

        try {
            Wallet updated = wallet.debit(command.amount(), command.referenceId(), command.reason());
            walletRepository.save(updated);
            WalletTransaction txn = latestTransaction(updated);
            publishDebitedEvent(updated, txn, command.correlationId());
            metrics.recordDebitSuccess(updated.walletId(), txn.amount(), System.nanoTime() - start);
            return new WalletOperationResult(updated.walletId(), updated.balance(), command.correlationId());
        } catch (WalletInsufficientFundsException ex) {
            publishDebitFailedEvent(wallet.walletId(), command.amount(), command.referenceId(), command.correlationId(), REASON_INSUFFICIENT_FUNDS);
            metrics.recordDebitFailure(wallet.walletId(), command.amount(), REASON_INSUFFICIENT_FUNDS, System.nanoTime() - start);
            throw ex;
        } catch (WalletDuplicateReferenceException ex) {
            WalletTransaction txn = wallet.findTransaction(command.referenceId()).orElseThrow(() -> ex);
            assertDuplicateMatches(command.referenceId(), WalletTransactionType.DEBIT, command.amount(), txn);
            publishDebitedEvent(wallet, txn, command.correlationId());
            metrics.recordDebitDuplicate(wallet.walletId(), command.referenceId());
            metrics.recordDebitSuccess(wallet.walletId(), txn.amount(), System.nanoTime() - start);
            return new WalletOperationResult(wallet.walletId(), wallet.balance(), command.correlationId());
        }
    }

    @Transactional
    public WalletOperationResult credit(CreditWalletCommand command) {
        Wallet wallet = loadWallet(command.walletId());
        verifyAccountOwnership(wallet, command.accountId());
        ensureCurrencyMatches(wallet, command.currency());

        Optional<WalletTransaction> duplicate = findTransaction(wallet, command.referenceId());
        if (duplicate.isPresent()) {
            WalletTransaction txn = duplicate.get();
            assertCreditDuplicateMatches(command.referenceId(), command.amount(), txn);
            publishCreditedEvent(wallet, txn, txn.reason(), command.correlationId());
            return new WalletOperationResult(wallet.walletId(), wallet.balance(), command.correlationId());
        }

        try {
            Wallet updated = wallet.payout(command.amount(), command.referenceId(), command.reason());
            walletRepository.save(updated);
            publishCreditedEvent(updated, latestTransaction(updated), command.reason(), command.correlationId());
            return new WalletOperationResult(updated.walletId(), updated.balance(), command.correlationId());
        } catch (WalletDuplicateReferenceException ex) {
            WalletTransaction txn = wallet.findTransaction(command.referenceId()).orElseThrow(() -> ex);
            assertCreditDuplicateMatches(command.referenceId(), command.amount(), txn);
            publishCreditedEvent(wallet, txn, txn.reason(), command.correlationId());
            return new WalletOperationResult(wallet.walletId(), wallet.balance(), command.correlationId());
        }
    }

    @Transactional
    public WalletOperationResult refund(RefundWalletCommand command) {
        long start = System.nanoTime();
        Wallet wallet;
        try {
            wallet = loadWallet(command.walletId());
        } catch (WalletNotFoundException ex) {
            metrics.recordRefundFailure(command.walletId(), command.amount(), REASON_WALLET_NOT_FOUND, System.nanoTime() - start);
            throw ex;
        }
        try {
            verifyAccountOwnership(wallet, command.accountId());
        } catch (WalletAccountMismatchException ex) {
            metrics.recordRefundFailure(wallet.walletId(), command.amount(), REASON_ACCOUNT_MISMATCH, System.nanoTime() - start);
            throw ex;
        }
        try {
            ensureCurrencyMatches(wallet, command.currency());
        } catch (IllegalArgumentException ex) {
            metrics.recordRefundFailure(wallet.walletId(), command.amount(), REASON_CURRENCY_MISMATCH, System.nanoTime() - start);
            throw ex;
        }

        Optional<WalletTransaction> duplicate = findTransaction(wallet, command.referenceId());
        if (duplicate.isPresent() && duplicate.get().type() == WalletTransactionType.REFUND) {
            WalletTransaction txn = duplicate.get();
            assertDuplicateMatches(command.referenceId(), WalletTransactionType.REFUND, command.amount(), txn);
            publishRefundedEvent(wallet, txn, txn.reason(), command.correlationId());
            metrics.recordRefundDuplicate(wallet.walletId(), command.referenceId());
            metrics.recordRefundSuccess(wallet.walletId(), txn.amount(), System.nanoTime() - start);
            return new WalletOperationResult(wallet.walletId(), wallet.balance(), command.correlationId());
        } else if (duplicate.isPresent()) {
            WalletTransaction txn = duplicate.get();
            metrics.recordRefundFailure(wallet.walletId(), command.amount(), "DUPLICATE_REFERENCE_CONFLICT", System.nanoTime() - start);
            throw duplicateReferenceTypeConflict(command.referenceId(), txn.type());
        }

        try {
            Wallet updated = wallet.refund(command.amount(), command.referenceId(), command.reason());
            walletRepository.save(updated);
            WalletTransaction txn = latestTransaction(updated);
            publishRefundedEvent(updated, txn, command.reason(), command.correlationId());
            metrics.recordRefundSuccess(updated.walletId(), txn.amount(), System.nanoTime() - start);
            return new WalletOperationResult(updated.walletId(), updated.balance(), command.correlationId());
        } catch (WalletDuplicateReferenceException ex) {
            WalletTransaction txn = wallet.findTransaction(command.referenceId()).orElseThrow(() -> ex);
            if (txn.type() == WalletTransactionType.REFUND) {
                assertDuplicateMatches(command.referenceId(), WalletTransactionType.REFUND, command.amount(), txn);
                publishRefundedEvent(wallet, txn, txn.reason(), command.correlationId());
                metrics.recordRefundDuplicate(wallet.walletId(), command.referenceId());
                metrics.recordRefundSuccess(wallet.walletId(), txn.amount(), System.nanoTime() - start);
                return new WalletOperationResult(wallet.walletId(), wallet.balance(), command.correlationId());
            }
            metrics.recordRefundFailure(wallet.walletId(), command.amount(), "DUPLICATE_REFERENCE_CONFLICT", System.nanoTime() - start);
            throw duplicateReferenceTypeConflict(command.referenceId(), txn.type());
        }
    }

    private Wallet loadWallet(String walletId) {
        return walletRepository.findByWalletId(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
    }

    private WalletTransaction latestTransaction(Wallet wallet) {
        return wallet.transactions().get(wallet.transactions().size() - 1);
    }

    private Optional<WalletTransaction> findTransaction(Wallet wallet, String referenceId) {
        if (referenceId == null || referenceId.isBlank()) {
            return Optional.empty();
        }
        return wallet.findTransaction(referenceId);
    }

    private void verifyAccountOwnership(Wallet wallet, String accountId) {
        if (accountId != null && !accountId.isBlank() && !wallet.accountId().equals(accountId)) {
            throw new WalletAccountMismatchException(wallet.walletId(), accountId, wallet.accountId());
        }
    }

    private void ensureCurrencyMatches(Wallet wallet, String currency) {
        if (currency != null && !currency.isBlank() && !wallet.currency().equals(currency)) {
            throw new IllegalArgumentException(
                    "Currency mismatch. Wallet currency=%s, requested=%s".formatted(wallet.currency(), currency));
        }
    }

    private boolean isCreditTransaction(WalletTransaction txn) {
        return txn.type() == WalletTransactionType.CREDIT || txn.type() == WalletTransactionType.PAYOUT;
    }

    private void assertCreditDuplicateMatches(String referenceId,
                                              BigDecimal requestedAmount,
                                              WalletTransaction existingTransaction) {
        if (!isCreditTransaction(existingTransaction)) {
            throw duplicateReferenceTypeConflict(referenceId, existingTransaction.type());
        }
        if (existingTransaction.amount().compareTo(requestedAmount) != 0) {
            throw new IllegalArgumentException(
                    "Reference %s amount mismatch. Existing=%s, requested=%s"
                            .formatted(referenceId, existingTransaction.amount(), requestedAmount));
        }
    }

    private IllegalArgumentException duplicateReferenceTypeConflict(String referenceId, WalletTransactionType existingType) {
        return new IllegalArgumentException(
                "Reference %s already exists as %s and cannot be reused for this command"
                        .formatted(referenceId, existingType));
    }

    private void assertDuplicateMatches(String referenceId,
                                        WalletTransactionType expectedType,
                                        BigDecimal requestedAmount,
                                        WalletTransaction existingTransaction) {
        if (existingTransaction.type() != expectedType) {
            throw duplicateReferenceTypeConflict(referenceId, existingTransaction.type());
        }
        if (existingTransaction.amount().compareTo(requestedAmount) != 0) {
            throw new IllegalArgumentException(
                    "Reference %s amount mismatch. Existing=%s, requested=%s"
                            .formatted(referenceId, existingTransaction.amount(), requestedAmount));
        }
    }

    private void publishDebitedEvent(Wallet wallet,
                                     WalletTransaction txn,
                                     String correlationId) {
        WalletDebitedData payload = new WalletDebitedData(
                wallet.walletId(),
                wallet.accountId(),
                txn.transactionId(),
                txn.amount(),
                txn.balanceAfter(),
                wallet.currency(),
                txn.referenceId(),
                txn.occurredAt());
        EventEnvelope<WalletDebitedData> envelope = envelope("account.wallet.debited.v1", correlationId, payload);
        eventGateway.publishWalletDebited(envelope);
    }

    private void publishCreditedEvent(Wallet wallet,
                                      WalletTransaction txn,
                                      String reason,
                                      String correlationId) {
        WalletCreditedData payload = new WalletCreditedData(
                wallet.walletId(),
                wallet.accountId(),
                txn.transactionId(),
                txn.amount(),
                txn.balanceAfter(),
                wallet.currency(),
                txn.referenceId(),
                reason,
                txn.occurredAt());
        EventEnvelope<WalletCreditedData> envelope = envelope("account.wallet.credited.v1", correlationId, payload);
        eventGateway.publishWalletCredited(envelope);
    }

    private void publishRefundedEvent(Wallet wallet,
                                      WalletTransaction txn,
                                      String reason,
                                      String correlationId) {
        WalletRefundedData payload = new WalletRefundedData(
                wallet.walletId(),
                wallet.accountId(),
                txn.transactionId(),
                txn.amount(),
                txn.balanceAfter(),
                wallet.currency(),
                txn.referenceId(),
                reason,
                txn.occurredAt());
        EventEnvelope<WalletRefundedData> envelope = envelope("account.wallet.refunded.v1", correlationId, payload);
        eventGateway.publishWalletRefunded(envelope);
    }

    private void publishDebitFailedEvent(String walletId,
                                         BigDecimal amount,
                                         String referenceId,
                                         String correlationId,
                                         String reason) {
        WalletDebitFailedData payload = new WalletDebitFailedData(
                walletId,
                amount,
                referenceId,
                reason
        );
        EventEnvelope<WalletDebitFailedData> envelope = envelope("account.wallet.debit-failed.v1", correlationId, payload);
        eventGateway.publishWalletDebitFailed(envelope);
    }

    private <T> EventEnvelope<T> envelope(String eventType, String correlationId, T payload) {
        String correlation = correlationId != null && !correlationId.isBlank() ? correlationId : UUID.randomUUID().toString();
        return new EventEnvelope<>(
                UUID.randomUUID().toString(),
                eventType,
                EVENT_VERSION,
                Instant.now(),
                correlation,
                SOURCE,
                payload
        );
    }
}
