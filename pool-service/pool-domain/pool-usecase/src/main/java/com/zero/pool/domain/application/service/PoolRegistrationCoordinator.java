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
        completeRegistration(betPlaced, (WalletDebitedData) null);
    }

    public void completeRegistration(BetPlacedData betPlaced, WalletDebitedData walletDebited) {
        completeRegistration(betPlaced, walletDebited, null);
    }

    public void completeRegistration(BetPlacedData betPlaced, String correlationId) {
        completeRegistration(betPlaced, null, correlationId);
    }

    public void completeRegistration(BetPlacedData betPlaced, WalletDebitedData walletDebited, String correlationId) {
        BetPlacedData trackedBet = pendingBetRepository.findByBetId(betPlaced.betId()).orElse(betPlaced);
        String effectiveCorrelationId = correlationId != null && !correlationId.isBlank()
                ? correlationId
                : trackedBet.betId();
        if (isTerminalStatus(trackedBet.status())) {
            return;
        }

        PoolDefinition definition = definitionRepository.findByPoolId(betPlaced.poolId())
                .orElse(null);
        if (definition == null) {
            reject(trackedBet, effectiveCorrelationId, BetRejectedReason.SYSTEM_ERROR, "Pool definition missing");
            return;
        }
        if (definition.status() != PoolStatus.ACTIVE) {
            BetRejectedReason reason = definition.status() == PoolStatus.CANCELLED
                    ? BetRejectedReason.INVALID_SELECTION
                    : BetRejectedReason.POOL_CLOSED;
            reject(trackedBet, effectiveCorrelationId, reason, "Pool %s not active (status=%s)".formatted(trackedBet.poolId(), definition.status()));
            return;
        }
        if (walletDebited != null && trackedBet.totalStake() != null && walletDebited.amount() != null
                && trackedBet.totalStake().compareTo(walletDebited.amount()) != 0) {
            reject(trackedBet, effectiveCorrelationId, BetRejectedReason.SYSTEM_ERROR, "Wallet debit mismatch for bet %s".formatted(trackedBet.betId()));
            return;
        }

        PoolRecordingService.PoolRecordResult result;
        try {
            result = recordingService.record(trackedBet);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            reject(trackedBet, effectiveCorrelationId, BetRejectedReason.SYSTEM_ERROR, ex.getMessage());
            return;
        }
        PoolSnapshot snapshot = result.snapshot();

        BetRegisteredData betRegistered = BetRegisteredData.withSelectionRef(
                trackedBet.betId(),
                trackedBet.ticketId(),
                trackedBet.poolId(),
                trackedBet.accountId(),
                trackedBet.totalStake(),
                result.selectionIndex(),
                result.selectionKey(),
                result.selectionRef(),
                snapshot.totalStake(),
                result.selectionTotal().setScale(2, RoundingMode.HALF_UP),
                trackedBet.currency(),
                Instant.now()
        );

        EventEnvelope<BetRegisteredData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                "betting.bet.registered.v1",
                "v1",
                betRegistered.registeredAt(),
                effectiveCorrelationId,
                "pool-service",
                betRegistered
        );
        eventGateway.publishBetRegistered(envelope);

        publishRegistrationEvents(trackedBet, effectiveCorrelationId, definition, result, snapshot);

        pendingBetRepository.save(withStatus(trackedBet, "REGISTERED"));

        projectionWriter.write(buildOddsView(snapshot, definition));
    }

    private void reject(BetPlacedData betPlaced, String correlationId, BetRejectedReason reason, String description) {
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
                correlationId,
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
                correlationId,
                "pool-service",
                payload
        );
        eventGateway.publishBetRejected(envelope);
        pendingBetRepository.save(withStatus(betPlaced, "REJECTED"));
    }

    private void publishRegistrationEvents(BetPlacedData betPlaced,
                                           String correlationId,
                                           PoolDefinition definition,
                                           PoolRecordingService.PoolRecordResult result,
                                           PoolSnapshot snapshot) {
        BigDecimal gross = snapshot.totalStake().setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = computeNet(gross, snapshot.commissionRate());
        int selectionIndex = Math.max(0, result.selectionIndex());

        PoolRegisterAcceptedData accepted = PoolRegisterAcceptedData.withSelectionRef(
                betPlaced.betId(),
                betPlaced.ticketId(),
                betPlaced.poolId(),
                definition.poolType().name(),
                betPlaced.accountId(),
                betPlaced.currency(),
                selectionIndex,
                result.selectionKey(),
                result.selectionRef(),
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
                correlationId,
                "pool-service",
                accepted
        );
        eventGateway.publishPoolRegisterAccepted(acceptedEnvelope);

        Map<String, BigDecimal> totals = snapshot.selectionTotals().entrySet().stream()
                .collect(LinkedHashMap::new,
                        (map, entry) -> map.put(entry.getKey(),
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
                correlationId,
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
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .limit(5)
                .map(entry -> new PoolRegisterAcceptedData.SelectionStake(
                        entry.getKey(),
                        entry.getValue().setScale(2, RoundingMode.HALF_UP)))
                .toList();
    }

    private PoolOddsView buildOddsView(PoolSnapshot snapshot, PoolDefinition definition) {
        BigDecimal gross = snapshot.totalStake();
        BigDecimal commissionRate = snapshot.commissionRate();
        BigDecimal net = commissionRate == null
                ? gross
                : gross.subtract(gross.multiply(commissionRate)).setScale(2, RoundingMode.HALF_UP);
        Map<Integer, BigDecimal> dividends = new LinkedHashMap<>();
        snapshot.selectionTotals().forEach((selection, total) -> {
            if (total != null && total.signum() > 0) {
                BigDecimal dividend = net.divide(total, 4, RoundingMode.HALF_UP);
                dividends.put(compatibilitySelectionIndex(selection), dividend);
            }
        });
        String raceId = snapshot.raceId() != null && !snapshot.raceId().isBlank()
                ? snapshot.raceId()
                : definition.raceId();
        return new PoolOddsView(
                snapshot.poolId(),
                raceId,
                snapshot.poolType(),
                gross,
                net,
                snapshot.currency(),
                dividends,
                snapshot.updatedAt()
        );
    }

    private boolean isTerminalStatus(String status) {
        if (status == null) {
            return false;
        }
        return "REGISTERED".equalsIgnoreCase(status) || "REJECTED".equalsIgnoreCase(status);
    }

    private int compatibilitySelectionIndex(String selectionKey) {
        if (selectionKey == null || selectionKey.isBlank()) {
            return -1;
        }
        int separator = selectionKey.indexOf(':');
        if (separator >= 0 && separator < selectionKey.length() - 1) {
            String suffix = selectionKey.substring(separator + 1);
            if (suffix.chars().allMatch(Character::isDigit)) {
                return Integer.parseInt(suffix);
            }
        }
        try {
            return Integer.parseInt(selectionKey);
        } catch (NumberFormatException ignored) {
            int hashed = selectionKey.hashCode();
            if (hashed == Integer.MIN_VALUE) {
                return 1;
            }
            int positive = Math.abs(hashed);
            return positive == 0 ? 1 : positive;
        }
    }

    private BetPlacedData withStatus(BetPlacedData source, String status) {
        return new BetPlacedData(
                source.ticketId(),
                source.betId(),
                source.accountId(),
                source.poolId(),
                source.selection(),
                source.totalStake(),
                source.currency(),
                source.channel(),
                status,
                source.placedAt()
        );
    }
}
