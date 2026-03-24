package com.zero.wagering.domain.application.service;

import com.zero.wagering.domain.core.BetDescriptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Aggregate snapshot for an in-flight bet placement saga.
 */
public record BetPlacementSaga(
        String requestId,
        String ticketId,
        String correlationId,
        String accountId,
        String walletId,
        String channel,
        String currency,
        List<BetDescriptor> betDescriptors,
        BetPlacementSagaStatus status,
        BigDecimal totalStake,
        Instant createdAt,
        Instant updatedAt,
        Instant walletDebitedAt,
        String failureReason) {

    public BetPlacementSaga {
        Objects.requireNonNull(ticketId, "ticketId");
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("requestId must be provided for saga tracking");
        }
        Objects.requireNonNull(correlationId, "correlationId");
        Objects.requireNonNull(accountId, "accountId");
        walletId = walletId == null || walletId.isBlank() ? accountId : walletId;
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(currency, "currency");
        betDescriptors = List.copyOf(Objects.requireNonNull(betDescriptors, "betDescriptors"));
        Objects.requireNonNull(status, "status");
        totalStake = Objects.requireNonNull(totalStake, "totalStake");
        if (totalStake.signum() <= 0) {
            throw new IllegalArgumentException("totalStake must be positive");
        }
        createdAt = Objects.requireNonNull(createdAt, "createdAt");
        updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public BetPlacementSaga withStatus(BetPlacementSagaStatus newStatus, Instant at) {
        return new BetPlacementSaga(
                requestId,
                ticketId,
                correlationId,
                accountId,
                walletId,
                channel,
                currency,
                betDescriptors,
                newStatus,
                totalStake,
                createdAt,
                Objects.requireNonNull(at, "at"),
                walletDebitedAt,
                failureReason
        );
    }

    public BetPlacementSaga markDebitConfirmed(String updatedWalletId, Instant occurredAt) {
        return new BetPlacementSaga(
                requestId,
                ticketId,
                correlationId,
                accountId,
                updatedWalletId != null && !updatedWalletId.isBlank() ? updatedWalletId : walletId,
                channel,
                currency,
                betDescriptors,
                BetPlacementSagaStatus.DEBIT_CONFIRMED,
                totalStake,
                createdAt,
                Objects.requireNonNull(occurredAt, "occurredAt"),
                occurredAt,
                failureReason
        );
    }

    public BetPlacementSaga markFailure(String reason, Instant at) {
        return new BetPlacementSaga(
                requestId,
                ticketId,
                correlationId,
                accountId,
                walletId,
                channel,
                currency,
                betDescriptors,
                BetPlacementSagaStatus.DEBIT_FAILED,
                totalStake,
                createdAt,
                Objects.requireNonNull(at, "at"),
                walletDebitedAt,
                reason
        );
    }

    public BetPlacementSaga markRefundRequested(String reason, Instant at) {
        return new BetPlacementSaga(
                requestId,
                ticketId,
                correlationId,
                accountId,
                walletId,
                channel,
                currency,
                betDescriptors,
                BetPlacementSagaStatus.REFUND_REQUESTED,
                totalStake,
                createdAt,
                Objects.requireNonNull(at, "at"),
                walletDebitedAt,
                reason
        );
    }

    public BetPlacementSaga markStaleReview(String action, Instant at) {
        String resolvedAction = action == null || action.isBlank() ? "UNKNOWN" : action;
        return new BetPlacementSaga(
                requestId,
                ticketId,
                correlationId,
                accountId,
                walletId,
                channel,
                currency,
                betDescriptors,
                status,
                totalStake,
                createdAt,
                Objects.requireNonNull(at, "at"),
                walletDebitedAt,
                "STALE_POOL_REQUESTED:%s".formatted(resolvedAction)
        );
    }
}
