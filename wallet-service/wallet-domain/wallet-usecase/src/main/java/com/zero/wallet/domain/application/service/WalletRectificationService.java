package com.zero.wallet.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.ReceivableCreatedData;
import com.zero.common.domain.events.wallet.ReceivableReducedData;
import com.zero.common.domain.events.wallet.ReceivableSettledData;
import com.zero.wallet.domain.application.service.model.WalletReceivable;
import com.zero.wallet.domain.core.Wallet;
import com.zero.wallet.domain.core.WalletTransaction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class WalletRectificationService {

    private static final String EVENT_VERSION = "v1";
    private static final String SOURCE = "wallet-service";

    private static final String EVENT_TYPE_RECEIVABLE_CREATED = "receivable.created.v1";
    private static final String EVENT_TYPE_RECEIVABLE_REDUCED = "receivable.reduced.v1";
    private static final String EVENT_TYPE_RECEIVABLE_SETTLED = "receivable.settled.v1";
    private static final String CHANNEL_WALLET_ACCOUNT = "WALLET_ACCOUNT";
    private static final String CHANNEL_RETAIL_CASH = "RETAIL_CASH";
    private static final String FINALITY_RECTIFIABLE = "RECTIFIABLE";
    private static final String FINALITY_BETTOR_FINAL = "BETTOR_FINAL";

    private final WalletRepository walletRepository;
    private final WalletReceivableRepository receivableRepository;
    private final WalletAdjustmentProcessingRepository adjustmentProcessingRepository;
    private final WalletEventGateway eventGateway;

    public WalletRectificationService(WalletRepository walletRepository,
                                      WalletReceivableRepository receivableRepository,
                                      WalletAdjustmentProcessingRepository adjustmentProcessingRepository,
                                      WalletEventGateway eventGateway) {
        this.walletRepository = walletRepository;
        this.receivableRepository = receivableRepository;
        this.adjustmentProcessingRepository = adjustmentProcessingRepository;
        this.eventGateway = eventGateway;
    }

    @Transactional
    public void handle(HandleBetAdjustmentCommand command) {
        if (!isRectifiableWalletChannel(command)) {
            return;
        }
        Wallet wallet = walletRepository.findByAccountId(command.accountId()).orElse(null);
        if (wallet == null) {
            return;
        }

        String identity = adjustmentIdentity(
                wallet.walletId(),
                command.betId(),
                command.poolId(),
                command.fromDividendVersion(),
                command.toDividendVersion()
        );
        if (adjustmentProcessingRepository.isProcessed(identity)) {
            return;
        }

        BigDecimal delta = scaleMoney(command.delta());
        if (delta.signum() < 0) {
            handleNegativeDelta(wallet, command, identity, delta.abs());
            adjustmentProcessingRepository.markProcessed(identity, wallet.walletId(), command.adjustmentEventId());
            return;
        }
        if (delta.signum() > 0) {
            handlePositiveDelta(wallet, command, identity, delta);
            adjustmentProcessingRepository.markProcessed(identity, wallet.walletId(), command.adjustmentEventId());
        }
    }

    private void handleNegativeDelta(Wallet wallet,
                                     HandleBetAdjustmentCommand command,
                                     String identity,
                                     BigDecimal receivableAmount) {
        if (receivableRepository.findByIdentity(
                wallet.walletId(),
                command.betId(),
                command.poolId(),
                command.fromDividendVersion(),
                command.toDividendVersion()).isPresent()) {
            return;
        }

        Instant occurredAt = command.occurredAt();
        String receivableId = deterministicReceivableId(identity);
        WalletReceivable receivable = new WalletReceivable(
                receivableId,
                wallet.accountId(),
                wallet.walletId(),
                receivableAmount,
                receivableAmount,
                resolveCurrency(wallet, command.currency()),
                command.betId(),
                command.raceId(),
                command.poolId(),
                command.fromDividendVersion(),
                command.toDividendVersion(),
                command.adjustmentEventId(),
                "ACTIVE",
                occurredAt,
                null
        );
        receivableRepository.save(receivable);
        publishReceivableCreated(receivable, command.correlationId(), occurredAt);
    }

    private void handlePositiveDelta(Wallet wallet,
                                     HandleBetAdjustmentCommand command,
                                     String identity,
                                     BigDecimal delta) {
        String currency = resolveCurrency(wallet, command.currency());
        Instant occurredAt = command.occurredAt();
        BigDecimal remainingCredit = delta;
        String allocationTransactionId = "adjustment-credit:" + identity;

        List<WalletReceivable> receivables = receivableRepository.findActiveByWalletIdOrderByCreatedAtAsc(wallet.walletId());
        for (WalletReceivable receivable : receivables) {
            if (remainingCredit.signum() <= 0) {
                break;
            }
            BigDecimal applied = min(remainingCredit, receivable.remainingAmount());
            if (applied.signum() <= 0) {
                continue;
            }
            WalletReceivable reduced = receivable.reduce(applied, occurredAt);
            receivableRepository.save(reduced);
            publishReceivableReduced(reduced, applied, allocationTransactionId, command.correlationId(), occurredAt, currency);
            if (!reduced.isActive()) {
                publishReceivableSettled(reduced, command.correlationId(), occurredAt);
            }
            remainingCredit = scaleMoney(remainingCredit.subtract(applied));
        }

        if (remainingCredit.signum() > 0) {
            Wallet updated = wallet.adjustment(
                    remainingCredit,
                    allocationTransactionId,
                    "RECTIFICATION_ADJUSTMENT_CREDIT"
            );
            walletRepository.save(updated);
            WalletTransaction txn = updated.transactions().get(updated.transactions().size() - 1);
            eventGateway.publishWalletCredited(new EventEnvelope<>(
                    UUID.randomUUID().toString(),
                    "account.wallet.credited.v1",
                    EVENT_VERSION,
                    occurredAt,
                    correlationId(command.correlationId(), command.adjustmentEventId()),
                    SOURCE,
                    new com.zero.common.domain.events.wallet.WalletCreditedData(
                            updated.walletId(),
                            updated.accountId(),
                            txn.transactionId(),
                            txn.amount(),
                            txn.balanceAfter(),
                            updated.currency(),
                            txn.referenceId(),
                            "RECTIFICATION_ADJUSTMENT_CREDIT",
                            txn.occurredAt()
                    )
            ));
        }
    }

    private void publishReceivableCreated(WalletReceivable receivable, String correlationId, Instant occurredAt) {
        eventGateway.publishReceivableCreated(new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_RECEIVABLE_CREATED,
                EVENT_VERSION,
                occurredAt,
                correlationId(correlationId, receivable.adjustmentEventId()),
                SOURCE,
                new ReceivableCreatedData(
                        receivable.receivableId(),
                        receivable.accountId(),
                        receivable.walletId(),
                        receivable.originalAmount(),
                        receivable.currency(),
                        receivable.betId(),
                        receivable.raceId(),
                        receivable.poolId(),
                        receivable.fromDividendVersion(),
                        receivable.toDividendVersion(),
                        receivable.adjustmentEventId(),
                        "ACTIVE",
                        occurredAt
                )
        ));
    }

    private void publishReceivableReduced(WalletReceivable receivable,
                                          BigDecimal appliedAmount,
                                          String transactionId,
                                          String correlationId,
                                          Instant occurredAt,
                                          String currency) {
        eventGateway.publishReceivableReduced(new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_RECEIVABLE_REDUCED,
                EVENT_VERSION,
                occurredAt,
                correlationId(correlationId, receivable.adjustmentEventId()),
                SOURCE,
                new ReceivableReducedData(
                        receivable.receivableId(),
                        receivable.walletId(),
                        appliedAmount,
                        receivable.remainingAmount(),
                        transactionId,
                        "ADJUSTMENT_CREDIT",
                        occurredAt,
                        currency
                )
        ));
    }

    private void publishReceivableSettled(WalletReceivable receivable,
                                          String correlationId,
                                          Instant occurredAt) {
        eventGateway.publishReceivableSettled(new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_RECEIVABLE_SETTLED,
                EVENT_VERSION,
                occurredAt,
                correlationId(correlationId, receivable.adjustmentEventId()),
                SOURCE,
                new ReceivableSettledData(
                        receivable.receivableId(),
                        receivable.walletId(),
                        occurredAt
                )
        ));
    }

    private String adjustmentIdentity(String walletId,
                                      String betId,
                                      String poolId,
                                      int fromDividendVersion,
                                      int toDividendVersion) {
        return walletId + "|" + betId + "|" + poolId + "|" + fromDividendVersion + "|" + toDividendVersion;
    }

    private String deterministicReceivableId(String identity) {
        return UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private String resolveCurrency(Wallet wallet, String requestedCurrency) {
        if (requestedCurrency == null || requestedCurrency.isBlank()) {
            return wallet.currency();
        }
        if (!wallet.currency().equals(requestedCurrency)) {
            throw new IllegalArgumentException("Currency mismatch wallet=" + wallet.currency() + " requested=" + requestedCurrency);
        }
        return requestedCurrency;
    }

    private String correlationId(String incomingCorrelationId, String fallback) {
        if (incomingCorrelationId != null && !incomingCorrelationId.isBlank()) {
            return incomingCorrelationId;
        }
        return fallback;
    }

    private BigDecimal min(BigDecimal left, BigDecimal right) {
        return left.compareTo(right) <= 0 ? left : right;
    }

    private BigDecimal scaleMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private boolean isRectifiableWalletChannel(HandleBetAdjustmentCommand command) {
        if (FINALITY_RECTIFIABLE.equalsIgnoreCase(command.bettorFinality())) {
            return true;
        }
        if (FINALITY_BETTOR_FINAL.equalsIgnoreCase(command.bettorFinality())) {
            return false;
        }
        if (CHANNEL_WALLET_ACCOUNT.equalsIgnoreCase(command.payoutChannel())) {
            return true;
        }
        if (CHANNEL_RETAIL_CASH.equalsIgnoreCase(command.payoutChannel())) {
            return false;
        }
        // Transitional fallback for pre-DATA-002 events without explicit channel/finality.
        return command.accountId() != null && !command.accountId().isBlank();
    }
}
