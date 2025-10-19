package com.zero.common.application.messaging;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.google.protobuf.Message;
import com.google.protobuf.StringValue;
import com.google.protobuf.Timestamp;
import com.google.type.Money;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetCancelledData;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.bets.BetSettlementStatus;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.notification.AdminAlertData;
import com.zero.common.domain.events.notification.UserAlertData;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.common.domain.events.wallet.WalletCreditedData;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.v1.Attribute;
import com.zero.common.v1.BetId;
import com.zero.common.v1.Channel;
import com.zero.events.bet.v1.BetCancelled;
import com.zero.events.bet.v1.BetPlaced;
import com.zero.events.common.v1.EventMetadata;
import com.zero.events.dividend.v1.DividendDeclared;
import com.zero.events.notification.v1.AdminAlert;
import com.zero.events.notification.v1.UserAlert;
import com.zero.events.pool.v1.BetSettled;
import com.zero.events.pool.v1.PoolSnapshot;
import com.zero.events.race.v1.RaceClosed;
import com.zero.events.race.v1.RaceOpened;
import com.zero.events.race.v1.RaceResultPublished;
import com.zero.events.settlement.v1.SettlementCompleted;
import com.zero.events.wallet.v1.WalletCredited;
import com.zero.events.wallet.v1.WalletCreditRequested;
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

    public Message toMessage(EventEnvelope<?> envelope) {
        Object payload = Objects.requireNonNull(envelope.payload(), "payload");
        if (payload instanceof BetPlacedData betPlaced) {
            return toBetPlaced(envelope, betPlaced);
        }
        if (payload instanceof BetCancelledData betCancelled) {
            return toBetCancelled(envelope, betCancelled);
        }
        if (payload instanceof BetSettledData betSettled) {
            return toBetSettled(envelope, betSettled);
        }
        if (payload instanceof PoolSnapshotData poolSnapshot) {
            return toPoolSnapshot(envelope, poolSnapshot);
        }
        if (payload instanceof PoolRegisterAcceptedData poolRegisterAccepted) {
            return toGenericJson(envelope, poolRegisterAccepted);
        }
        if (payload instanceof PoolRegisterRejectedData poolRegisterRejected) {
            return toGenericJson(envelope, poolRegisterRejected);
        }
        if (payload instanceof PoolTotalsUpdatedData poolTotalsUpdated) {
            return toGenericJson(envelope, poolTotalsUpdated);
        }
        if (payload instanceof DividendDeclaredData dividendDeclared) {
            return toDividendDeclared(envelope, dividendDeclared);
        }
        if (payload instanceof SettlementCompletedData settlementCompleted) {
            return toSettlementCompleted(envelope, settlementCompleted);
        }
        if (payload instanceof WalletCreditRequestedData walletCreditRequested) {
            return toWalletCreditRequested(envelope, walletCreditRequested);
        }
        if (payload instanceof WalletRefundRequestedData walletRefundRequested) {
            return toWalletRefundRequested(envelope, walletRefundRequested);
        }
        if (payload instanceof WalletDebitedData walletDebited) {
            return toWalletDebited(envelope, walletDebited);
        }
        if (payload instanceof WalletCreditedData walletCredited) {
            return toWalletCredited(envelope, walletCredited);
        }
        if (payload instanceof WalletRefundedData walletRefunded) {
            return toWalletRefunded(envelope, walletRefunded);
        }
        if (payload instanceof RaceOpenedData raceOpened) {
            return toRaceOpened(envelope, raceOpened);
        }
        if (payload instanceof RaceClosedData raceClosed) {
            return toRaceClosed(envelope, raceClosed);
        }
        if (payload instanceof RaceResultPublishedData raceResult) {
            return toRaceResultPublished(envelope, raceResult);
        }
        if (payload instanceof UserAlertData userAlert) {
            return toUserAlert(envelope, userAlert);
        }
        if (payload instanceof AdminAlertData adminAlert) {
            return toAdminAlert(envelope, adminAlert);
        }
        throw new IllegalArgumentException("Unsupported payload type for protobuf mapping: " + payload.getClass().getName());
    }

    private Message toGenericJson(EventEnvelope<?> envelope, Object payload) {
        String json = toJsonString(payload);
        return StringValue.newBuilder()
                .setValue(json)
                .build();
    }

    private String toJsonString(Object payload) {
        if (payload == null) {
            return "null";
        }
        // Simple JSON serialization tailored for record-like payloads
        if (payload instanceof PoolRegisterAcceptedData accepted) {
            StringBuilder builder = new StringBuilder();
            builder.append('{')
                    .append("\"betId\":\"").append(escape(accepted.betId())).append('\"')
                    .append(",\"ticketId\":\"").append(escape(accepted.ticketId())).append('\"')
                    .append(",\"poolId\":\"").append(escape(accepted.poolId())).append('\"')
                    .append(",\"poolType\":\"").append(escape(accepted.poolType())).append('\"')
                    .append(",\"accountId\":\"").append(escape(accepted.accountId())).append('\"')
                    .append(",\"currency\":\"").append(escape(accepted.currency())).append('\"')
                    .append(",\"totalStake\":").append(number(accepted.totalStake()))
                    .append(",\"grossPool\":").append(number(accepted.grossPool()))
                    .append(",\"netPool\":").append(number(accepted.netPool()))
                    .append(",\"registeredAt\":\"").append(accepted.registeredAt()).append('\"')
                    .append(",\"topSelections\":[");
            for (int i = 0; i < accepted.topSelections().size(); i++) {
                PoolRegisterAcceptedData.SelectionStake stake = accepted.topSelections().get(i);
                builder.append('{')
                        .append("\"selectionKey\":\"").append(escape(stake.selectionKey())).append('\"')
                        .append(",\"totalStake\":").append(number(stake.totalStake()))
                        .append('}');
                if (i < accepted.topSelections().size() - 1) {
                    builder.append(',');
                }
            }
            builder.append(']').append('}');
            return builder.toString();
        }
        if (payload instanceof PoolRegisterRejectedData rejected) {
            return "{" +
                    "\"betId\":\"" + escape(rejected.betId()) + "\"," +
                    "\"ticketId\":\"" + escape(rejected.ticketId()) + "\"," +
                    "\"poolId\":\"" + escape(rejected.poolId()) + "\"," +
                    "\"reason\":\"" + escape(rejected.reason()) + "\"," +
                    "\"description\":\"" + escape(rejected.description()) + "\"," +
                    "\"rejectedAt\":\"" + rejected.rejectedAt() + "\"" +
                    "}";
        }
        if (payload instanceof PoolTotalsUpdatedData totals) {
            StringBuilder builder = new StringBuilder();
            builder.append('{')
                    .append("\"poolId\":\"").append(escape(totals.poolId())).append('\"')
                    .append(",\"poolType\":\"").append(escape(totals.poolType())).append('\"')
                    .append(",\"grossPool\":").append(number(totals.grossPool()))
                    .append(",\"netPool\":").append(number(totals.netPool()))
                    .append(",\"updatedAt\":\"").append(totals.updatedAt()).append('\"')
                    .append(",\"selectionTotals\":{");
            var iterator = totals.selectionTotals().entrySet().iterator();
            while (iterator.hasNext()) {
                var entry = iterator.next();
                builder.append("\"").append(escape(entry.getKey())).append("\":")
                        .append(number(entry.getValue()));
                if (iterator.hasNext()) {
                    builder.append(',');
                }
            }
            builder.append('}').append('}');
            return builder.toString();
        }
        return '\"' + escape(payload.toString()) + '\"';
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String number(BigDecimal value) {
        return value == null ? "null" : value.stripTrailingZeros().toPlainString();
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
        for (Map.Entry<Integer, BigDecimal> entry : data.dividends().entrySet()) {
            Money money = toMoney(entry.getValue(), data.currency());
            if (money != null) {
                builder.putDividends(entry.getKey(), money);
            }
        }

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
        try {
            return Channel.valueOf(normalised);
        } catch (IllegalArgumentException ex) {
            return Channel.CHANNEL_UNSPECIFIED;
        }
    }

    private String toOutcome(BetSettlementStatus status) {
        return status != null ? status.name() : "";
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
