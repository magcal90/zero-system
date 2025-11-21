package com.zero.pool.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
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

    public void completeRegistration(BetPlacedData betPlaced) {
        completeRegistration(betPlaced, null);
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
        if (walletDebited != null && betPlaced.totalStake() != null && walletDebited.amount() != null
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

        publishRegistrationEvents(betPlaced, definition, result, snapshot);

        pendingBetRepository.delete(betPlaced.betId());

        projectionWriter.write(buildOddsView(snapshot));
    }

    private void reject(BetPlacedData betPlaced, BetRejectedReason reason, String description) {
        PoolRegisterRejectedData rejectedEvent = new PoolRegisterRejectedData(
                betPlaced.betId(),
                betPlaced.ticketId(),
                betPlaced.poolId(),
                reason.name(),
                description,
                Instant.now()
        );
        EventEnvelope<PoolRegisterRejectedData> rejectedEnvelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "pool.register.rejected.v1",
                "v1",
                rejectedEvent.rejectedAt(),
                betPlaced.betId(),
                "pool-service",
                rejectedEvent
        );
        eventGateway.publishPoolRegisterRejected(rejectedEnvelope);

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

    private void publishRegistrationEvents(BetPlacedData betPlaced,
                                           PoolDefinition definition,
                                           PoolRecordingService.PoolRecordResult result,
                                           PoolSnapshot snapshot) {
        BigDecimal gross = snapshot.totalStake().setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = computeNet(gross, snapshot.commissionRate());
        int selectionIndex = Math.max(0, result.selectionIndex());

        PoolRegisterAcceptedData accepted = new PoolRegisterAcceptedData(
                betPlaced.betId(),
                betPlaced.ticketId(),
                betPlaced.poolId(),
                definition.poolType().name(),
                betPlaced.accountId(),
                betPlaced.currency(),
                selectionIndex,
                betPlaced.totalStake(),
                gross,
                net,
                Instant.now(),
                topSelections(snapshot)
        );
        EventEnvelope<PoolRegisterAcceptedData> acceptedEnvelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "pool.register.accepted.v1",
                "v1",
                accepted.registeredAt(),
                betPlaced.betId(),
                "pool-service",
                accepted
        );
        eventGateway.publishPoolRegisterAccepted(acceptedEnvelope);

        Map<String, BigDecimal> totals = snapshot.selectionTotals().entrySet().stream()
                .collect(LinkedHashMap::new,
                        (map, entry) -> map.put(String.valueOf(entry.getKey()),
                                entry.getValue().setScale(2, RoundingMode.HALF_UP)),
                        LinkedHashMap::putAll);
        PoolTotalsUpdatedData totalsUpdated = new PoolTotalsUpdatedData(
                snapshot.poolId(),
                snapshot.poolType(),
                gross,
                net,
                totals,
                snapshot.currency(),
                snapshot.updatedAt()
        );
        EventEnvelope<PoolTotalsUpdatedData> totalsEnvelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "pool.totals.updated.v1",
                "v1",
                snapshot.updatedAt(),
                betPlaced.betId(),
                "pool-service",
                totalsUpdated
        );
        eventGateway.publishPoolTotalsUpdated(totalsEnvelope);
    }

    private BigDecimal computeNet(BigDecimal gross, BigDecimal commissionRate) {
        if (commissionRate == null) {
            return gross.setScale(2, RoundingMode.HALF_UP);
        }
        return gross.subtract(gross.multiply(commissionRate)).setScale(2, RoundingMode.HALF_UP);
    }

    private java.util.List<PoolRegisterAcceptedData.SelectionStake> topSelections(PoolSnapshot snapshot) {
        return snapshot.selectionTotals().entrySet().stream()
                .sorted(Map.Entry.<Integer, BigDecimal>comparingByValue().reversed())
                .limit(5)
                .map(entry -> new PoolRegisterAcceptedData.SelectionStake(
                        String.valueOf(entry.getKey()),
                        entry.getValue().setScale(2, RoundingMode.HALF_UP)))
                .toList();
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
                snapshot.currency(),
                dividends,
                snapshot.updatedAt()
        );
    }
}
