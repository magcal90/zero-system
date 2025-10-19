package com.zero.pool.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolSnapshot;
import com.zero.pool.domain.core.PoolStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class PoolRegistrationCoordinator {

    private final PoolRecordingService recordingService;
    private final PoolEventGateway eventGateway;
    private final PoolDefinitionRepository definitionRepository;
    private final PendingBetRepository pendingBetRepository;
    private final PoolOddsProjectionWriter projectionWriter;

    public PoolRegistrationCoordinator(PoolRecordingService recordingService,
                                       PoolEventGateway eventGateway,
                                       PoolDefinitionRepository definitionRepository,
                                       PendingBetRepository pendingBetRepository,
                                       PoolOddsProjectionWriter projectionWriter) {
        this.recordingService = recordingService;
        this.eventGateway = eventGateway;
        this.definitionRepository = definitionRepository;
        this.pendingBetRepository = pendingBetRepository;
        this.projectionWriter = projectionWriter;
    }

    public void completeRegistration(BetPlacedData betPlaced, WalletDebitedData walletDebited) {
        PoolDefinition definition = definitionRepository.findByPoolId(betPlaced.poolId())
                .orElse(null);
        if (definition == null) {
            reject(betPlaced, BetRejectedReason.SYSTEM_ERROR, "Pool definition missing");
            return;
        }
        if (definition.status() != PoolStatus.ACTIVE) {
            BetRejectedReason reason = definition.status() == PoolStatus.CANCELLED
                    ? BetRejectedReason.INVALID_SELECTION
                    : BetRejectedReason.POOL_CLOSED;
            reject(betPlaced, reason, "Pool %s not active (status=%s)".formatted(betPlaced.poolId(), definition.status()));
            return;
        }
        if (betPlaced.totalStake() != null && walletDebited.amount() != null
                && betPlaced.totalStake().compareTo(walletDebited.amount()) != 0) {
            reject(betPlaced, BetRejectedReason.SYSTEM_ERROR, "Wallet debit mismatch for bet %s".formatted(betPlaced.betId()));
            return;
        }

        PoolRecordingService.PoolRecordResult result;
        try {
            result = recordingService.record(betPlaced);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            reject(betPlaced, BetRejectedReason.SYSTEM_ERROR, ex.getMessage());
            return;
        }
        PoolSnapshot snapshot = result.snapshot();

        BetRegisteredData betRegistered = new BetRegisteredData(
                betPlaced.betId(),
                betPlaced.ticketId(),
                betPlaced.poolId(),
                betPlaced.accountId(),
                betPlaced.totalStake(),
                result.selectionIndex(),
                snapshot.totalStake(),
                result.selectionTotal().setScale(2, RoundingMode.HALF_UP),
                betPlaced.currency(),
                Instant.now()
        );

        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.bet.registered.v1",
                "v1",
                betRegistered.registeredAt(),
                betPlaced.betId(),
                "pool-service",
                betRegistered
        );
        eventGateway.publishBetRegistered(envelope);

        pendingBetRepository.delete(betPlaced.betId());

        projectionWriter.write(buildOddsView(snapshot));
    }

    private void reject(BetPlacedData betPlaced, BetRejectedReason reason, String description) {
        BetRejectedData payload = new BetRejectedData(
                betPlaced.betId(),
                betPlaced.ticketId(),
                betPlaced.accountId(),
                betPlaced.poolId(),
                reason,
                description,
                Instant.now()
        );
        EventEnvelope<BetRejectedData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.bet.rejected.v1",
                "v1",
                payload.rejectedAt(),
                betPlaced.betId(),
                "pool-service",
                payload
        );
        eventGateway.publishBetRejected(envelope);
        pendingBetRepository.delete(betPlaced.betId());
    }

    private PoolOddsView buildOddsView(PoolSnapshot snapshot) {
        BigDecimal gross = snapshot.totalStake();
        BigDecimal commissionRate = snapshot.commissionRate();
        BigDecimal net = commissionRate == null
                ? gross
                : gross.subtract(gross.multiply(commissionRate)).setScale(2, RoundingMode.HALF_UP);
        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        snapshot.selectionTotals().forEach((selection, total) -> {
            if (total != null && total.signum() > 0) {
                BigDecimal dividend = net.divide(total, 4, RoundingMode.HALF_UP);
                dividends.put(selection, dividend);
            }
        });
        return new PoolOddsView(
                snapshot.poolId(),
                snapshot.raceId(),
                snapshot.poolType(),
                gross,
                net,
                dividends,
                snapshot.updatedAt()
        );
    }
}
