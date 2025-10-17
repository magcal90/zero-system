package com.zero.wallet.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import com.zero.wallet.domain.core.WalletInsufficientFundsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class WalletApplicationService {

    private static final String EVENT_VERSION = "v1";
    private static final String SOURCE = "wallet-service";

    private final WalletRepository walletRepository;
    private final WalletEventGateway eventGateway;

    public WalletApplicationService(WalletRepository walletRepository,
                                    WalletEventGateway eventGateway) {
        this.walletRepository = walletRepository;
        this.eventGateway = eventGateway;
    }

    @Transactional
    public WalletOperationResult debit(DebitWalletCommand command) {
        Wallet wallet = loadWallet(command.walletId());
        try {
            verifyAccountOwnership(wallet, command.accountId());
        } catch (WalletAccountMismatchException ex) {
            publishDebitFailedEvent(wallet, command.amount(), command.referenceId(), command.correlationId(), "ACCOUNT_MISMATCH");
            throw ex;
        }
        try {
            ensureCurrencyMatches(wallet, command.currency());
        } catch (IllegalArgumentException ex) {
            publishDebitFailedEvent(wallet, command.amount(), command.referenceId(), command.correlationId(), "CURRENCY_MISMATCH");
            throw ex;
        }
        Wallet updated;
        try {
            updated = wallet.debit(command.amount(), command.referenceId(), command.reason());
        } catch (WalletInsufficientFundsException ex) {
            publishDebitFailedEvent(wallet, command.amount(), command.referenceId(), command.correlationId(), "INSUFFICIENT_FUNDS");
            throw ex;
        }
        walletRepository.save(updated);
        publishDebitedEvent(updated, latestTransaction(updated), command.correlationId());
        return new WalletOperationResult(updated.walletId(), updated.balance(), command.correlationId());
    }

    @Transactional
    public WalletOperationResult credit(CreditWalletCommand command) {
        Wallet wallet = loadWallet(command.walletId());
        try {
            verifyAccountOwnership(wallet, command.accountId());
        } catch (WalletAccountMismatchException ex) {
            publishDebitFailedEvent(wallet, command.amount(), command.referenceId(), command.correlationId(), "ACCOUNT_MISMATCH");
            throw ex;
        }
        try {
            ensureCurrencyMatches(wallet, command.currency());
        } catch (IllegalArgumentException ex) {
            publishDebitFailedEvent(wallet, command.amount(), command.referenceId(), command.correlationId(), "CURRENCY_MISMATCH");
            throw ex;
        }
        Wallet updated = wallet.payout(command.amount(), command.referenceId(), command.reason());
        walletRepository.save(updated);
        publishCreditedEvent(updated, latestTransaction(updated), command.reason(), command.correlationId());
        return new WalletOperationResult(updated.walletId(), updated.balance(), command.correlationId());
    }

    @Transactional
    public WalletOperationResult refund(RefundWalletCommand command) {
        Wallet wallet = loadWallet(command.walletId());
        verifyAccountOwnership(wallet, command.accountId());
        ensureCurrencyMatches(wallet, command.currency());
        Wallet updated = wallet.refund(command.amount(), command.referenceId(), command.reason());
        walletRepository.save(updated);
        publishRefundedEvent(updated, latestTransaction(updated), command.reason(), command.correlationId());
        return new WalletOperationResult(updated.walletId(), updated.balance(), command.correlationId());
    }

    private Wallet loadWallet(String walletId) {
        return walletRepository.findByWalletId(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
    }

    private WalletTransaction latestTransaction(Wallet wallet) {
        return wallet.transactions().get(wallet.transactions().size() - 1);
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

    private void publishDebitFailedEvent(Wallet wallet,
                                         BigDecimal amount,
                                         String referenceId,
                                         String correlationId,
                                         String reason) {
        WalletDebitFailedData payload = new WalletDebitFailedData(
                wallet.walletId(),
                amount,
                referenceId,
                reason
        );
        EventEnvelope<WalletDebitFailedData> envelope = envelope("wallet.debit.failed", correlationId, payload);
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
