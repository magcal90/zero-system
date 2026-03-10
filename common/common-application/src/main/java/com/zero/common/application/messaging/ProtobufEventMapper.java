package com.zero.common.application.messaging;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.protobuf.Message;
import com.google.protobuf.Timestamp;
import com.google.type.Money;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetCancelledData;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetSettlementStatus;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.notification.AdminAlertData;
import com.zero.common.domain.events.notification.UserAlertData;
import com.zero.common.domain.events.pool.PoolActivatedData;
import com.zero.common.domain.events.pool.PoolCancelledData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.events.race.RaceCancelledData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.race.RaceCreatedData;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.common.domain.events.settlement.LegSettledData;
import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.BetAdjustmentReason;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.v1.Attribute;
import com.zero.common.v1.BetId;
import com.zero.common.v1.Channel;
import com.zero.events.bet.v1.BetCancelled;
import com.zero.events.bet.v1.BetPlaced;
import com.zero.events.bet.v1.BetRegistered;
import com.zero.events.common.v1.EventMetadata;
import com.zero.events.dividend.v1.DividendDeclared;
import com.zero.events.notification.v1.AdminAlert;
import com.zero.events.notification.v1.UserAlert;
import com.zero.events.pool.v1.BetSettled;
import com.zero.events.pool.v1.PoolActivated;
import com.zero.events.pool.v1.PoolCancelled;
import com.zero.events.pool.v1.PoolRegisterAccepted;
import com.zero.events.pool.v1.PoolRegisterRejected;
import com.zero.events.pool.v1.PoolRegisterRequested;
import com.zero.events.pool.v1.PoolSnapshot;
import com.zero.events.pool.v1.PoolTotalsUpdated;
import com.zero.events.race.v1.RaceCancelled;
import com.zero.events.race.v1.RaceClosed;
import com.zero.events.race.v1.RaceCreated;
import com.zero.events.race.v1.RaceOpened;
import com.zero.events.race.v1.RaceResultPublished;
import com.zero.events.settlement.v1.LegOutcome;
import com.zero.events.settlement.v1.LegSettled;
import com.zero.events.settlement.v1.BetAdjustmentComputed;
import com.zero.events.settlement.v1.SettlementCompleted;
import com.zero.events.ticket.v1.TicketBet;
import com.zero.events.ticket.v1.TicketIssued;
import com.zero.events.ticket.v1.TicketUpdated;
import com.zero.events.wallet.v1.WalletCredited;
import com.zero.events.wallet.v1.WalletCreditRequested;
import com.zero.events.wallet.v1.WalletDebitFailed;
import com.zero.events.wallet.v1.WalletDebitRequested;
import com.zero.events.wallet.v1.WalletDebited;
import com.zero.events.wallet.v1.WalletRefunded;
import com.zero.events.wallet.v1.WalletRefundRequested;
import com.zero.selection.v1.BetSelectionMask;
import com.zero.selection.v1.PoolType;

/**
 * Maps domain envelopes to the generated Protobuf event payloads so Kafka publishers
 * can reuse the canonical contract classes.
 */
public class ProtobufEventMapper {

    private final List<PayloadMapping<?>> payloadMappings;

    public ProtobufEventMapper() {
        this.payloadMappings = List.of(
                mapping(BetPlacedData.class, this::toBetPlaced),
                mapping(PoolRegistrationRequestedData.class, this::toPoolRegisterRequested),
                mapping(BetRegisteredData.class, this::toBetRegistered),
                mapping(BetCancelledData.class, this::toBetCancelled),
                mapping(BetSettledData.class, this::toBetSettled),
                mapping(PoolSnapshotData.class, this::toPoolSnapshot),
                mapping(PoolRegisterAcceptedData.class, this::toPoolRegisterAccepted),
                mapping(PoolRegisterRejectedData.class, this::toPoolRegisterRejected),
                mapping(PoolTotalsUpdatedData.class, this::toPoolTotalsUpdated),
                mapping(PoolActivatedData.class, this::toPoolActivated),
                mapping(PoolCancelledData.class, this::toPoolCancelled),
                mapping(DividendDeclaredData.class, this::toDividendDeclared),
                mapping(LegSettledData.class, this::toLegSettled),
                mapping(BetAdjustmentComputedData.class, this::toBetAdjustmentComputed),
                mapping(SettlementCompletedData.class, this::toSettlementCompleted),
                mapping(WalletDebitRequestedData.class, this::toWalletDebitRequested),
                mapping(WalletCreditRequestedData.class, this::toWalletCreditRequested),
                mapping(WalletRefundRequestedData.class, this::toWalletRefundRequested),
                mapping(WalletDebitedData.class, this::toWalletDebited),
                mapping(WalletDebitFailedData.class, this::toWalletDebitFailed),
                mapping(WalletCreditedData.class, this::toWalletCredited),
                mapping(WalletRefundedData.class, this::toWalletRefunded),
                mapping(TicketIssuedData.class, this::toTicketIssued),
                mapping(TicketUpdatedData.class, this::toTicketUpdated),
                mapping(RaceCreatedData.class, this::toRaceCreated),
                mapping(RaceOpenedData.class, this::toRaceOpened),
                mapping(RaceClosedData.class, this::toRaceClosed),
                mapping(RaceCancelledData.class, this::toRaceCancelled),
                mapping(RaceResultPublishedData.class, this::toRaceResultPublished),
                mapping(UserAlertData.class, this::toUserAlert),
                mapping(AdminAlertData.class, this::toAdminAlert)
        );
    }

    public Message toMessage(EventEnvelope<?> envelope) {
        Object payload = Objects.requireNonNull(envelope.payload(), "payload");
        for (PayloadMapping<?> mapping : payloadMappings) {
            if (mapping.supports(payload)) {
                return mapping.map(envelope, payload);
            }
        }
        throw new IllegalArgumentException("Unsupported payload type for protobuf mapping: " + payload.getClass().getName());
    }

    private PoolRegisterRequested toPoolRegisterRequested(EventEnvelope<?> envelope,
                                                          PoolRegistrationRequestedData data) {
        PoolRegisterRequested.Builder builder = PoolRegisterRequested.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setBet(toBetId(data.ticketId(), data.betId()))
                .setTicketId(data.ticketId())
                .setAccountId(data.accountId())
                .setPoolId(data.poolId())
                .setCombinationsCount(data.combinationsCount());

        maybeSet(builder::setRaceId, data.raceId());
        if (data.product() != null) {
            builder.setProductType(data.product().name());
        }
        maybeSet(builder::setTotalStake, toMoney(data.totalStake(), data.currency()));
        maybeSet(builder::setUnitPrice, toMoney(data.unitPrice(), data.currency()));
        maybeSet(builder::setRequestedAt, toTimestamp(data.requestedAt()));
        maybeSet(builder::setChannel, toChannel(data.channel()));
        if (data.betUnit() != null) {
            builder.setBetUnit(data.betUnit().stripTrailingZeros().toPlainString());
        }
        if (data.selections() != null) {
            data.selections().stream()
                    .map(this::toSelectionMask)
                    .filter(Objects::nonNull)
                    .forEach(builder::addSelections);
        }
        return builder.build();
    }

    private BetRegistered toBetRegistered(EventEnvelope<?> envelope,
                                          BetRegisteredData data) {
        BetRegistered.Builder builder = BetRegistered.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setBet(toBetId(data.ticketId(), data.betId()))
                .setPoolId(data.poolId())
                .setSelectionIndex(data.selectionIndex());

        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setStakeAmount, toMoney(data.stake(), data.currency()));
        maybeSet(builder::setPoolTotal, toMoney(data.poolTotal(), data.currency()));
        maybeSet(builder::setSelectionTotal, toMoney(data.selectionTotal(), data.currency()));
        maybeSet(builder::setRegisteredAt, toTimestamp(data.registeredAt()));

        return builder.build();
    }

    private PoolRegisterAccepted toPoolRegisterAccepted(EventEnvelope<?> envelope,
                                                        PoolRegisterAcceptedData data) {
        PoolRegisterAccepted.Builder builder = PoolRegisterAccepted.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setBet(toBetId(data.ticketId(), data.betId()))
                .setTicketId(data.ticketId())
                .setPoolId(data.poolId())
                .setPoolType(data.poolType())
                .setSelectionIndex(data.selectionIndex());

        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setTotalStake, toMoney(data.totalStake(), data.currency()));
        maybeSet(builder::setGrossPool, toMoney(data.grossPool(), data.currency()));
        maybeSet(builder::setNetPool, toMoney(data.netPool(), data.currency()));
        maybeSet(builder::setRegisteredAt, toTimestamp(data.registeredAt()));

        data.topSelections().stream()
                .map(stake -> {
                    PoolRegisterAccepted.SelectionStake.Builder stakeBuilder = PoolRegisterAccepted.SelectionStake.newBuilder()
                            .setSelectionKey(stake.selectionKey());
                    maybeSet(stakeBuilder::setTotalStake, toMoney(stake.totalStake(), data.currency()));
                    return stakeBuilder.build();
                })
                .forEach(builder::addTopSelections);

        return builder.build();
    }

    private PoolRegisterRejected toPoolRegisterRejected(EventEnvelope<?> envelope,
                                                        PoolRegisterRejectedData data) {
        PoolRegisterRejected.Builder builder = PoolRegisterRejected.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setBet(toBetId(data.ticketId(), data.betId()))
                .setTicketId(data.ticketId())
                .setPoolId(data.poolId());

        maybeSet(builder::setReasonCode, data.reason());
        maybeSet(builder::setDescription, data.description());
        maybeSet(builder::setRejectedAt, toTimestamp(data.rejectedAt()));

        return builder.build();
    }

    private PoolTotalsUpdated toPoolTotalsUpdated(EventEnvelope<?> envelope,
                                                  PoolTotalsUpdatedData data) {
        PoolTotalsUpdated.Builder builder = PoolTotalsUpdated.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setPoolId(data.poolId())
                .setPoolType(data.poolType());

        maybeSet(builder::setGrossPool, toMoney(data.grossPool(), data.currency()));
        maybeSet(builder::setNetPool, toMoney(data.netPool(), data.currency()));
        maybeSet(builder::setUpdatedAt, toTimestamp(data.updatedAt()));
        data.selectionTotals().forEach((selectionKey, total) -> {
            Money money = toMoney(total, data.currency());
            if (money != null) {
                builder.putSelectionTotals(selectionKey, money);
            }
        });
        return builder.build();
    }

    private PoolActivated toPoolActivated(EventEnvelope<?> envelope,
                                          PoolActivatedData data) {
        PoolActivated.Builder builder = PoolActivated.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setPoolId(data.poolId())
                .setRaceId(data.raceId())
                .setPoolCode(data.poolCode());

        maybeSet(builder::setActivatedAt, toTimestamp(data.activatedAt()));
        return builder.build();
    }

    private PoolCancelled toPoolCancelled(EventEnvelope<?> envelope,
                                          PoolCancelledData data) {
        PoolCancelled.Builder builder = PoolCancelled.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setPoolId(data.poolId())
                .setRaceId(data.raceId())
                .setPoolCode(data.poolCode());

        maybeSet(builder::setReason, data.reason());
        maybeSet(builder::setCancelledAt, toTimestamp(data.cancelledAt()));
        return builder.build();
    }

    private BetPlaced toBetPlaced(EventEnvelope<?> envelope, BetPlacedData data) {
        BetPlaced.Builder builder = BetPlaced.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setBet(toBetId(data.ticketId(), data.betId()))
                .setChannel(toChannel(data.channel()));

        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setPoolId, data.poolId());
        maybeSet(builder::setStakeAmount, toMoney(data.totalStake(), data.currency()));
        maybeSet(builder::setPlacedAt, toTimestamp(data.placedAt()));
        maybeSet(builder::setStatus, data.status());

        BetSelectionMask selectionMask = toSelectionMask(data.selection());
        if (selectionMask != null) {
            builder.setSelection(selectionMask);
        }

        return builder.build();
    }

    private BetCancelled toBetCancelled(EventEnvelope<?> envelope, BetCancelledData data) {
        BetCancelled.Builder builder = BetCancelled.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setBet(toBetId(data.ticketId(), data.betId()))
                .setReasonCode(data.reasonCode());

        maybeSet(builder::setPoolId, data.poolId());
        maybeSet(builder::setCancelledAt, toTimestamp(data.cancelledAt()));

        return builder.build();
    }

    private BetSettled toBetSettled(EventEnvelope<?> envelope, BetSettledData data) {
        BetSettled.Builder builder = BetSettled.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setBet(toBetId(data.ticketId(), data.betId()))
                .setOutcome(toOutcome(data.status()));

        maybeSet(builder::setSettlementId, data.settlementId());
        maybeSet(builder::setPoolId, data.poolId());
        maybeSet(builder::setPayout, toMoney(data.payoutAmount(), data.currency()));
        maybeSet(builder::setRefund, toMoney(data.refundAmount(), data.currency()));
        maybeSet(builder::setSettledAt, toTimestamp(data.settledAt()));

        return builder.build();
    }

    private PoolSnapshot toPoolSnapshot(EventEnvelope<?> envelope, PoolSnapshotData data) {
        PoolSnapshot.Builder builder = PoolSnapshot.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setPoolId(data.poolId())
                .setRaceId(data.raceId());

        maybeSet(builder::setGrossTotal, toMoney(data.grossTotal(), data.currency()));
        maybeSet(builder::setNetTotal, toMoney(data.netTotal(), data.currency()));
        maybeSet(builder::setSnapshotAt, toTimestamp(data.snapshotAt()));
        maybeSet(builder::setState, data.state());
        if (data.totalBets() != null) {
            builder.setTotalBets(data.totalBets());
        }
        for (Map.Entry<Integer, BigDecimal> entry : data.selectionTotals().entrySet()) {
            Money money = toMoney(entry.getValue(), data.currency());
            if (money != null) {
                builder.putSelectionTotals(entry.getKey(), money);
            }
        }

        return builder.build();
    }

    private DividendDeclared toDividendDeclared(EventEnvelope<?> envelope, DividendDeclaredData data) {
        DividendDeclared.Builder builder = DividendDeclared.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setPoolId(data.poolId())
                .setRaceId(data.raceId());

        maybeSet(builder::setDeclaredAt, toTimestamp(data.declaredAt()));
        maybeSet(builder::setRuleVersion, data.ruleVersion());
        maybeSet(builder::setRoundingMode, data.roundingMode());
        builder.setResultVersion(data.resultVersion());
        builder.setDividendVersion(data.dividendVersion());
        builder.setPreviousDividendVersion(data.previousDividendVersion());
        for (Map.Entry<Integer, BigDecimal> entry : data.dividends().entrySet()) {
            Money money = toMoney(entry.getValue(), data.currency());
            if (money != null) {
                builder.putDividends(entry.getKey(), money);
            }
        }

        return builder.build();
    }

    private LegSettled toLegSettled(EventEnvelope<?> envelope, LegSettledData data) {
        LegSettled.Builder builder = LegSettled.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setWorkflowId(data.workflowId())
                .setBet(toBetId(data.ticketId(), data.betId()))
                .setLegNumber(data.legNumber())
                .setOutcome(toLegOutcome(data.outcome()))
                .setFinalLeg(data.finalLeg());

        maybeSet(builder::setPoolId, data.poolId());
        maybeSet(builder::setRaceId, data.raceId());
        maybeSet(builder::setCarryForwardAmount, toMoney(data.carryForwardAmount(), data.currency()));
        maybeSet(builder::setPayoutAmount, toMoney(data.payoutAmount(), data.currency()));
        maybeSet(builder::setRefundAmount, toMoney(data.refundAmount(), data.currency()));
        maybeSet(builder::setSettledAt, toTimestamp(data.settledAt()));
        maybeSet(builder::setRemarks, data.remarks());

        return builder.build();
    }

    private BetAdjustmentComputed toBetAdjustmentComputed(EventEnvelope<?> envelope, BetAdjustmentComputedData data) {
        BetAdjustmentComputed.Builder builder = BetAdjustmentComputed.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setBetId(data.betId())
                .setRaceId(data.raceId())
                .setPoolId(data.poolId())
                .setFromDividendVersion(data.fromDividendVersion())
                .setToDividendVersion(data.toDividendVersion())
                .setReason(toAdjustmentReason(data.reason()));

        maybeSet(builder::setTicketId, data.ticketId());
        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setOccurredAt, toTimestamp(data.occurredAt()));
        maybeSet(builder::setOldPayout, toMoney(data.oldPayout(), data.currency()));
        maybeSet(builder::setNewPayout, toMoney(data.newPayout(), data.currency()));
        maybeSet(builder::setDelta, toMoney(data.delta(), data.currency()));
        maybeSet(builder::setPayoutChannel, data.payoutChannel());
        maybeSet(builder::setBettorFinality, data.bettorFinality());
        return builder.build();
    }

    private SettlementCompleted toSettlementCompleted(EventEnvelope<?> envelope, SettlementCompletedData data) {
        SettlementCompleted.Builder builder = SettlementCompleted.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setSettlementId(data.settlementId())
                .setPoolId(data.poolId());

        maybeSet(builder::setTotalPayout, toMoney(data.totalPayout(), data.currency()));
        if (data.totalBets() != null) {
            builder.setTotalBets(data.totalBets());
        }
        maybeSet(builder::setStatus, data.status());
        maybeSet(builder::setCompletedAt, toTimestamp(data.completedAt()));

        return builder.build();
    }

    private WalletDebitRequested toWalletDebitRequested(EventEnvelope<?> envelope, WalletDebitRequestedData data) {
        WalletDebitRequested.Builder builder = WalletDebitRequested.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setWalletId, data.walletId());
        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setAmount, toMoney(data.amount(), data.currency()));
        maybeSet(builder::setReferenceId, data.referenceId());
        maybeSet(builder::setReasonCode, data.reason());
        maybeSet(builder::setRequestedAt, toTimestamp(data.requestedAt()));
        maybeSet(builder::setCorrelationId, data.correlationId());
        maybeSet(builder::setRequestId, data.requestId());

        return builder.build();
    }

    private WalletCreditRequested toWalletCreditRequested(EventEnvelope<?> envelope, WalletCreditRequestedData data) {
        WalletCreditRequested.Builder builder = WalletCreditRequested.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setWalletId, data.walletId());
        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setAmount, toMoney(data.amount(), data.currency()));
        maybeSet(builder::setReferenceId, data.referenceId());
        maybeSet(builder::setReasonCode, data.reason());
        maybeSet(builder::setRequestedAt, toTimestamp(data.requestedAt()));
        maybeSet(builder::setCorrelationId, data.correlationId());
        maybeSet(builder::setRequestId, data.requestId());

        return builder.build();
    }

    private WalletRefundRequested toWalletRefundRequested(EventEnvelope<?> envelope, WalletRefundRequestedData data) {
        WalletRefundRequested.Builder builder = WalletRefundRequested.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setWalletId, data.walletId());
        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setAmount, toMoney(data.amount(), data.currency()));
        maybeSet(builder::setReferenceId, data.referenceId());
        maybeSet(builder::setReasonCode, data.reason());
        maybeSet(builder::setRequestedAt, toTimestamp(data.requestedAt()));
        maybeSet(builder::setCorrelationId, data.correlationId());
        maybeSet(builder::setRequestId, data.requestId());

        return builder.build();
    }

    private WalletDebited toWalletDebited(EventEnvelope<?> envelope, WalletDebitedData data) {
        WalletDebited.Builder builder = WalletDebited.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setWalletId, data.walletId());
        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setTransactionId, data.transactionId());
        maybeSet(builder::setAmount, toMoney(data.amount(), data.currency()));
        maybeSet(builder::setBalanceAfter, toMoney(data.balanceAfter(), data.currency()));
        maybeSet(builder::setReferenceId, data.referenceId());
        maybeSet(builder::setOccurredAt, toTimestamp(data.debitedAt()));

        return builder.build();
    }

    private WalletDebitFailed toWalletDebitFailed(EventEnvelope<?> envelope, WalletDebitFailedData data) {
        WalletDebitFailed.Builder builder = WalletDebitFailed.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setWalletId, data.walletId());
        maybeSet(builder::setAmount, toMoney(data.amount(), null));
        maybeSet(builder::setReferenceId, data.referenceId());
        maybeSet(builder::setReason, data.reason());

        return builder.build();
    }

    private WalletCredited toWalletCredited(EventEnvelope<?> envelope, WalletCreditedData data) {
        WalletCredited.Builder builder = WalletCredited.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setWalletId, data.walletId());
        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setTransactionId, data.transactionId());
        maybeSet(builder::setAmount, toMoney(data.amount(), data.currency()));
        maybeSet(builder::setBalanceAfter, toMoney(data.balanceAfter(), data.currency()));
        maybeSet(builder::setReferenceId, data.referenceId());
        maybeSet(builder::setReasonCode, data.reasonCode());
        maybeSet(builder::setOccurredAt, toTimestamp(data.creditedAt()));

        return builder.build();
    }

    private WalletRefunded toWalletRefunded(EventEnvelope<?> envelope, WalletRefundedData data) {
        WalletRefunded.Builder builder = WalletRefunded.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setWalletId, data.walletId());
        maybeSet(builder::setAccountId, data.accountId());
        maybeSet(builder::setTransactionId, data.transactionId());
        maybeSet(builder::setAmount, toMoney(data.amount(), data.currency()));
        maybeSet(builder::setBalanceAfter, toMoney(data.balanceAfter(), data.currency()));
        maybeSet(builder::setReferenceId, data.referenceId());
        maybeSet(builder::setReasonCode, data.reasonCode());
        maybeSet(builder::setOccurredAt, toTimestamp(data.refundedAt()));

        return builder.build();
    }

    private TicketIssued toTicketIssued(EventEnvelope<?> envelope, TicketIssuedData data) {
        TicketIssued.Builder builder = TicketIssued.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setTicketId(data.ticketId())
                .setAccountId(data.accountId())
                .setAcceptedCount(data.acceptedCount())
                .setRejectedCount(data.rejectedCount());

        maybeSet(builder::setChannel, toChannel(data.channel()));
        if (data.currency() != null) {
            builder.setCurrency(data.currency());
        }
        maybeSet(builder::setTotalStake, toMoney(data.totalStake(), data.currency()));
        maybeSet(builder::setIssuedAt, toTimestamp(data.issuedAt()));

        data.bets().stream()
                .map(bet -> toTicketBet(bet, data.currency()))
                .forEach(builder::addBets);

        return builder.build();
    }

    private TicketBet toTicketBet(TicketIssuedData.TicketBet bet, String currency) {
        TicketBet.Builder builder = TicketBet.newBuilder()
                .setBetId(bet.betId())
                .setPoolId(bet.poolId())
                .setProduct(bet.product().name())
                .setCombinationsCount(bet.combinationsCount());

        if (bet.betUnit() != null) {
            builder.setBetUnit(bet.betUnit().stripTrailingZeros().toPlainString());
        }
        maybeSet(builder::setBaseStake, toMoney(bet.baseStake(), currency));
        maybeSet(builder::setTotalStake, toMoney(bet.totalStake(), currency));
        maybeSet(builder::setAcceptedAt, toTimestamp(bet.acceptedAt()));
        bet.selections().stream()
                .map(this::toSelectionMask)
                .filter(Objects::nonNull)
                .forEach(builder::addSelections);
        return builder.build();
    }

    private TicketUpdated toTicketUpdated(EventEnvelope<?> envelope, TicketUpdatedData data) {
        TicketUpdated.Builder builder = TicketUpdated.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setTicketId(data.ticketId())
                .setAccountId(data.accountId())
                .setStatus(data.status());

        maybeSet(builder::setRefundAmount, toMoney(data.refundAmount(), data.currency()));
        if (data.currency() != null) {
            builder.setCurrency(data.currency());
        }
        maybeSet(builder::setReasonCode, data.reasonCode());
        maybeSet(builder::setUpdatedAt, toTimestamp(data.updatedAt()));
        return builder.build();
    }

    private RaceCreated toRaceCreated(EventEnvelope<?> envelope, RaceCreatedData data) {
        RaceCreated.Builder builder = RaceCreated.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setRaceId(data.raceId())
                .setMeetingId(data.meetingId());

        if (data.raceNumber() != null) {
            builder.setRaceNumber(data.raceNumber());
        }
        maybeSet(builder::setScheduledStartTime, toTimestamp(data.scheduledStart()));
        maybeSet(builder::setMeetingName, data.meetingName());
        maybeSet(builder::setVenue, data.venue());
        return builder.build();
    }

    private RaceOpened toRaceOpened(EventEnvelope<?> envelope, RaceOpenedData data) {
        RaceOpened.Builder builder = RaceOpened.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setRaceId(data.raceId());

        maybeSet(builder::setMeetingId, data.meetingId());
        if (data.raceNumber() != null) {
            builder.setRaceNumber(data.raceNumber());
        }
        builder.addAllPoolIds(data.poolIds());
        maybeSet(builder::setScheduledStart, toTimestamp(data.scheduledStart()));
        maybeSet(builder::setOpenedAt, toTimestamp(data.openedAt()));

        return builder.build();
    }

    private RaceClosed toRaceClosed(EventEnvelope<?> envelope, RaceClosedData data) {
        RaceClosed.Builder builder = RaceClosed.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setRaceId(data.raceId())
                .setClosureReason(data.closureReason());

        builder.addAllPoolIds(data.poolIds());
        maybeSet(builder::setClosedAt, toTimestamp(data.closedAt()));

        return builder.build();
    }

    private RaceCancelled toRaceCancelled(EventEnvelope<?> envelope, RaceCancelledData data) {
        RaceCancelled.Builder builder = RaceCancelled.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setRaceId(data.raceId())
                .setMeetingId(data.meetingId());

        if (data.raceNumber() != null) {
            builder.setRaceNumber(data.raceNumber());
        }
        maybeSet(builder::setReason, data.reason());
        maybeSet(builder::setCancelledAt, toTimestamp(data.cancelledAt()));
        return builder.build();
    }

    private RaceResultPublished toRaceResultPublished(EventEnvelope<?> envelope, RaceResultPublishedData data) {
        RaceResultPublished.Builder builder = RaceResultPublished.newBuilder()
                .setMetadata(toMetadata(envelope))
                .setRaceId(data.raceId());

        builder.addAllPlacings(toRunnerResults(data.placings()));
        builder.addAllScratchedRunners(data.scratchedRunners());
        maybeSet(builder::setPublishedAt, toTimestamp(data.publishedAt()));
        maybeSet(builder::setRuleVersion, data.ruleVersion());

        return builder.build();
    }

    private UserAlert toUserAlert(EventEnvelope<?> envelope, UserAlertData data) {
        UserAlert.Builder builder = UserAlert.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setAlertId, data.alertId());
        maybeSet(builder::setUserId, data.userId());
        maybeSet(builder::setChannel, data.channel());
        maybeSet(builder::setTarget, data.target());
        maybeSet(builder::setMessage, data.message());
        maybeSet(builder::setSourceEvent, data.sourceEvent());
        maybeSet(builder::setCreatedAt, toTimestamp(data.createdAt()));
        appendAttributes(builder::addAttributes, data.attributes());

        return builder.build();
    }

    private AdminAlert toAdminAlert(EventEnvelope<?> envelope, AdminAlertData data) {
        AdminAlert.Builder builder = AdminAlert.newBuilder()
                .setMetadata(toMetadata(envelope));

        maybeSet(builder::setAlertId, data.alertId());
        maybeSet(builder::setSeverity, data.severity());
        maybeSet(builder::setComponent, data.component());
        maybeSet(builder::setMessage, data.message());
        maybeSet(builder::setSourceEvent, data.sourceEvent());
        maybeSet(builder::setCreatedAt, toTimestamp(data.createdAt()));
        appendAttributes(builder::addAttributes, data.attributes());

        return builder.build();
    }

    private static <T> PayloadMapping<T> mapping(Class<T> type, PayloadMapper<T> mapper) {
        return new PayloadMapping<>(type, mapper);
    }

    private static final class PayloadMapping<T> {
        private final Class<T> type;
        private final PayloadMapper<T> mapper;

        private PayloadMapping(Class<T> type, PayloadMapper<T> mapper) {
            this.type = type;
            this.mapper = mapper;
        }

        private boolean supports(Object payload) {
            return type.isInstance(payload);
        }

        private Message map(EventEnvelope<?> envelope, Object payload) {
            return mapper.map(envelope, type.cast(payload));
        }
    }

    @FunctionalInterface
    private interface PayloadMapper<T> {
        Message map(EventEnvelope<?> envelope, T payload);
    }

    private EventMetadata toMetadata(EventEnvelope<?> envelope) {
        EventMetadata.Builder builder = EventMetadata.newBuilder()
                .setEventId(envelope.eventId())
                .setEventType(envelope.eventType())
                .setEventVersion(envelope.eventVersion())
                .setCorrelationId(envelope.correlationId())
                .setSource(envelope.source());

        Timestamp timestamp = toTimestamp(envelope.timestamp());
        if (timestamp != null) {
            builder.setOccurredAt(timestamp);
        }

        return builder.build();
    }

    private BetId toBetId(String ticketId, String betId) {
        BetId.Builder builder = BetId.newBuilder();
        maybeSet(builder::setTicketId, ticketId);
        maybeSet(builder::setBetId, betId);
        return builder.build();
    }

    private Channel toChannel(String channel) {
        if (channel == null || channel.isBlank()) {
            return Channel.CHANNEL_UNSPECIFIED;
        }
        String normalised = channel.trim().toUpperCase().replace('-', '_');
        String resolved = switch (normalised) {
            case "ONLINE" -> "ONLINE_APP";
            case "RETAIL" -> "RETAIL_TERMINAL";
            default -> normalised;
        };
        try {
            return Channel.valueOf(resolved);
        } catch (IllegalArgumentException ex) {
            return Channel.CHANNEL_UNSPECIFIED;
        }
    }

    private String toOutcome(BetSettlementStatus status) {
        return status != null ? status.name() : "";
    }

    private LegOutcome toLegOutcome(LegSettlementOutcome outcome) {
        if (outcome == null) {
            return LegOutcome.LEG_OUTCOME_UNSPECIFIED;
        }
        return switch (outcome) {
            case WIN -> LegOutcome.LEG_OUTCOME_WIN;
            case LOSS -> LegOutcome.LEG_OUTCOME_LOSS;
            case REFUND -> LegOutcome.LEG_OUTCOME_REFUND;
            case VOID -> LegOutcome.LEG_OUTCOME_VOID;
        };
    }

    private BetAdjustmentComputed.AdjustmentReason toAdjustmentReason(BetAdjustmentReason reason) {
        if (reason == null) {
            return BetAdjustmentComputed.AdjustmentReason.ADJUSTMENT_REASON_UNSPECIFIED;
        }
        return switch (reason) {
            case RESULT_RECTIFIED -> BetAdjustmentComputed.AdjustmentReason.RESULT_RECTIFIED;
            case OTHER -> BetAdjustmentComputed.AdjustmentReason.OTHER;
        };
    }

    private Timestamp toTimestamp(Instant instant) {
        if (instant == null) {
            return null;
        }
        return Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build();
    }

    private Money toMoney(BigDecimal amount, String currency) {
        if (amount == null) {
            return null;
        }
        BigDecimal scaled = amount.setScale(9, RoundingMode.HALF_UP);
        BigDecimal unitsPart = scaled.setScale(0, RoundingMode.DOWN);
        long units = unitsPart.longValueExact();
        BigDecimal nanosPart = scaled.subtract(unitsPart);
        int nanos = nanosPart.movePointRight(9).intValueExact();

        Money.Builder builder = Money.newBuilder()
                .setUnits(units)
                .setNanos(nanos);
        if (currency != null && !currency.isBlank()) {
            builder.setCurrencyCode(currency);
        }
        return builder.build();
    }

    private BetSelectionMask toSelectionMask(BetSelection selection) {
        if (selection == null) {
            return null;
        }
        BetSelectionMask.Builder builder = BetSelectionMask.newBuilder()
                .setPoolType(toPoolType(selection.poolType()))
                .setSelectionFormat(toSelectionFormat(selection.selectionFormat()))
                .addAllPlaceMasks(selection.placeMasks());
        if (selection.lineCount() != null) {
            builder.setLineCount(selection.lineCount());
        }
        selection.metadata().forEach((key, value) -> {
            builder.addMetadataKeys(key);
            builder.addMetadataValues(value);
        });
        return builder.build();
    }

    private PoolType toPoolType(BetPoolType poolType) {
        if (poolType == null) {
            return PoolType.POOL_TYPE_UNSPECIFIED;
        }
        return switch (poolType) {
            case WIN -> PoolType.POOL_WIN;
            case PLACE -> PoolType.POOL_PLACE;
            case FORECAST -> PoolType.POOL_FORECAST;
            case PLACE_FORECAST -> PoolType.POOL_PLACE_FORECAST;
            case TIERCE -> PoolType.POOL_TIERCE;
            case TRIO -> PoolType.POOL_TRIO;
            case QUADRO -> PoolType.POOL_QUADRO;
            case QUARTET -> PoolType.POOL_QUARTET;
            case TRIPLE_TRIO -> PoolType.POOL_TRIPLE_TRIO;
            case ROLL_WIN -> PoolType.POOL_ROLL_WIN;
        };
    }

    private com.zero.selection.v1.SelectionFormat toSelectionFormat(SelectionFormat format) {
        if (format == null) {
            return com.zero.selection.v1.SelectionFormat.SELECTION_FORMAT_UNSPECIFIED;
        }
        return switch (format) {
            case SIMPLE -> com.zero.selection.v1.SelectionFormat.SELECTION_SIMPLE;
            case BOX -> com.zero.selection.v1.SelectionFormat.SELECTION_BOX;
            case BANKER -> com.zero.selection.v1.SelectionFormat.SELECTION_BANKER;
            case DOUBLE_BANKER -> com.zero.selection.v1.SelectionFormat.SELECTION_DOUBLE_BANKER;
            case SYSTEM -> com.zero.selection.v1.SelectionFormat.SELECTION_SYSTEM;
        };
    }

    private List<com.zero.events.race.v1.RaceRunnerResult> toRunnerResults(List<RaceRunnerResult> placings) {
        return placings.stream()
                .map(this::toRunnerResult)
                .toList();
    }

    private com.zero.events.race.v1.RaceRunnerResult toRunnerResult(RaceRunnerResult runner) {
        com.zero.events.race.v1.RaceRunnerResult.Builder builder = com.zero.events.race.v1.RaceRunnerResult.newBuilder();
        if (runner != null) {
            if (runner.position() != null) {
                builder.setPosition(runner.position());
            }
            maybeSet(builder::setRunnerNumber, runner.runnerNumber());
            builder.setDeadHeat(runner.deadHeat());
        }
        return builder.build();
    }

    private <T> void maybeSet(java.util.function.Consumer<T> setter, T value) {
        if (value != null) {
            setter.accept(value);
        }
    }

    private void appendAttributes(java.util.function.Consumer<Attribute> adder, Map<String, String> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return;
        }
        attributes.forEach((key, value) -> {
            Attribute attribute = Attribute.newBuilder()
                    .setKey(key)
                    .setValue(value)
                    .build();
            adder.accept(attribute);
        });
    }
}
