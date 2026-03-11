package com.zero.common.application.messaging;

import com.google.protobuf.Any;
import com.google.protobuf.Message;
import com.google.protobuf.Timestamp;
import com.google.type.Money;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.common.domain.events.settlement.BetAdjustmentComputedData;
import com.zero.common.domain.events.settlement.BetAdjustmentReason;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.common.domain.events.wallet.WalletDebitFailedData;
import com.zero.common.domain.events.wallet.WalletRefundedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.v1.Attribute;
import com.zero.events.common.v1.EventEnvelope;
import com.zero.events.common.v1.EventMetadata;
import com.zero.events.bet.v1.BetPlaced;
import com.zero.events.bet.v1.BetRegistered;
import com.zero.events.dividend.v1.DividendDeclared;
import com.zero.events.pool.v1.PoolRegisterRequested;
import com.zero.events.pool.v1.PoolSnapshot;
import com.zero.events.race.v1.RaceClosed;
import com.zero.events.race.v1.RaceResultPublished;
import com.zero.events.race.v1.RaceRunnerResultOrBuilder;
import com.zero.events.settlement.v1.BetAdjustmentComputed;
import com.zero.events.wallet.v1.WalletDebited;
import com.zero.events.wallet.v1.WalletCreditRequested;
import com.zero.events.wallet.v1.WalletDebitRequested;
import com.zero.events.wallet.v1.WalletDebitFailed;
import com.zero.events.wallet.v1.WalletRefunded;
import com.zero.events.wallet.v1.WalletRefundRequested;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.math.BigDecimal;

/**
 * Maps domain {@link EventEnvelope} to the protobuf envelope and back.
 * Currently supports the payload types used by dividend flows; extend as needed.
 */
public class ProtobufEnvelopeMapper {

    private static final String ATTR_PRODUCED_AT = "producedAt";
    private static final String ATTR_PARTITION_KEY = "partitionKey";
    private static final String ATTR_SCHEMA_REF = "schemaRef";
    private static final String ATTR_SCHEMA_VERSION = "schemaVersion";
    private static final String ATTR_TENANT_ID = "tenantId";
    private static final String ATTR_CAUSATION_ID = "causationId";

    private final ProtobufEventMapper payloadMapper;

    public ProtobufEnvelopeMapper(ProtobufEventMapper payloadMapper) {
        this.payloadMapper = payloadMapper;
    }

    public EventEnvelope toProto(com.zero.common.domain.events.EventEnvelope<?> envelope) {
        Objects.requireNonNull(envelope, "envelope");
        Message payloadMessage = payloadMapper.toMessage(envelope);
        EventMetadata metadata = toMetadata(envelope);
        return EventEnvelope.newBuilder()
                .setMetadata(metadata)
                .setPayload(Any.pack(payloadMessage))
                .build();
    }

    public <T> com.zero.common.domain.events.EventEnvelope<T> fromProto(EventEnvelope protoEnvelope, Class<T> targetType) {
        Objects.requireNonNull(protoEnvelope, "protoEnvelope");
        Objects.requireNonNull(targetType, "targetType");
        Object domainPayload = unpackPayload(protoEnvelope, targetType);
        @SuppressWarnings("unchecked")
        T payload = (T) domainPayload;

        EventMetadata metadata = protoEnvelope.getMetadata();
        Map<String, String> attributes = toAttributesMap(metadata);

        Instant occurredAt = fromTimestamp(metadata.getOccurredAt());
        Instant producedAt = attributes.containsKey(ATTR_PRODUCED_AT)
                ? Instant.parse(attributes.get(ATTR_PRODUCED_AT))
                : occurredAt;

        com.zero.common.domain.events.EventEnvelope.Builder<T> builder =
                com.zero.common.domain.events.EventEnvelope.<T>builder(
                                metadata.getEventId(),
                                metadata.getEventType(),
                                metadata.getEventVersion(),
                                occurredAt,
                                metadata.getSource(),
                                payload)
                        .correlationId(metadata.getCorrelationId())
                        .producedAt(producedAt);

        maybeSet(attributes.remove(ATTR_PARTITION_KEY), builder::partitionKey);
        maybeSet(attributes.remove(ATTR_SCHEMA_REF), builder::schemaRef);
        maybeSet(attributes.remove(ATTR_SCHEMA_VERSION), builder::schemaVersion);
        maybeSet(attributes.remove(ATTR_TENANT_ID), builder::tenantId);
        maybeSet(attributes.remove(ATTR_CAUSATION_ID), builder::causationId);

        if (!attributes.isEmpty()) {
            builder.metadata(attributes);
        }

        return builder.build();
    }

    private EventMetadata toMetadata(com.zero.common.domain.events.EventEnvelope<?> envelope) {
        EventMetadata.Builder builder = EventMetadata.newBuilder()
                .setEventId(envelope.eventId())
                .setEventType(envelope.eventType())
                .setEventVersion(envelope.eventVersion())
                .setOccurredAt(toTimestamp(envelope.occurredAt()))
                .setCorrelationId(envelope.correlationId())
                .setSource(envelope.source());
        addAttribute(builder, ATTR_PRODUCED_AT, envelope.producedAt().toString());
        envelope.partitionKey().ifPresent(value -> addAttribute(builder, ATTR_PARTITION_KEY, value));
        envelope.schemaRef().ifPresent(value -> addAttribute(builder, ATTR_SCHEMA_REF, value));
        envelope.schemaVersion().ifPresent(value -> addAttribute(builder, ATTR_SCHEMA_VERSION, value));
        envelope.tenantId().ifPresent(value -> addAttribute(builder, ATTR_TENANT_ID, value));
        envelope.causationId().ifPresent(value -> addAttribute(builder, ATTR_CAUSATION_ID, value));
        envelope.metadata().forEach((key, value) -> addAttribute(builder, key, value));
        return builder.build();
    }

    private <T> Object unpackPayload(EventEnvelope protoEnvelope, Class<T> targetType) {
        try {
            if (targetType == PoolSnapshotData.class) {
                PoolSnapshot message = protoEnvelope.getPayload().unpack(PoolSnapshot.class);
                return fromPoolSnapshot(message);
            }
            if (targetType == RaceResultPublishedData.class) {
                RaceResultPublished message = protoEnvelope.getPayload().unpack(RaceResultPublished.class);
                return fromRaceResult(message);
            }
            if (targetType == DividendDeclaredData.class) {
                DividendDeclared message = protoEnvelope.getPayload().unpack(DividendDeclared.class);
                return fromDividendDeclared(message);
            }
            if (targetType == BetPlacedData.class) {
                BetPlaced message = protoEnvelope.getPayload().unpack(BetPlaced.class);
                return fromBetPlaced(message);
            }
            if (targetType == BetRegisteredData.class) {
                BetRegistered message = protoEnvelope.getPayload().unpack(BetRegistered.class);
                return fromBetRegistered(message);
            }
            if (targetType == BetRejectedData.class) {
                throw new IllegalArgumentException("BetRejectedData does not have a protobuf contract mapping");
            }
            if (targetType == PoolRegistrationRequestedData.class) {
                PoolRegisterRequested message = protoEnvelope.getPayload().unpack(PoolRegisterRequested.class);
                return fromPoolRegisterRequested(message);
            }
            if (targetType == RaceClosedData.class) {
                RaceClosed message = protoEnvelope.getPayload().unpack(RaceClosed.class);
                return fromRaceClosed(message);
            }
            if (targetType == WalletDebitedData.class) {
                WalletDebited message = protoEnvelope.getPayload().unpack(WalletDebited.class);
                return fromWalletDebited(message);
            }
            if (targetType == WalletDebitRequestedData.class) {
                WalletDebitRequested message = protoEnvelope.getPayload().unpack(WalletDebitRequested.class);
                return fromWalletDebitRequested(message);
            }
            if (targetType == WalletCreditRequestedData.class) {
                WalletCreditRequested message = protoEnvelope.getPayload().unpack(WalletCreditRequested.class);
                return fromWalletCreditRequested(message);
            }
            if (targetType == WalletRefundRequestedData.class) {
                WalletRefundRequested message = protoEnvelope.getPayload().unpack(WalletRefundRequested.class);
                return fromWalletRefundRequested(message);
            }
            if (targetType == WalletDebitFailedData.class) {
                WalletDebitFailed message = protoEnvelope.getPayload().unpack(WalletDebitFailed.class);
                return fromWalletDebitFailed(message);
            }
            if (targetType == WalletRefundedData.class) {
                WalletRefunded message = protoEnvelope.getPayload().unpack(WalletRefunded.class);
                return fromWalletRefunded(message);
            }
            if (targetType == BetAdjustmentComputedData.class) {
                BetAdjustmentComputed message = protoEnvelope.getPayload().unpack(BetAdjustmentComputed.class);
                return fromBetAdjustmentComputed(message);
            }
        } catch (Exception ex) {
            throw new IllegalArgumentException("Unable to unpack payload for " + targetType.getName(), ex);
        }
        throw new IllegalArgumentException("Unsupported payload type for unpacking: " + targetType.getName());
    }

    private PoolSnapshotData fromPoolSnapshot(PoolSnapshot proto) {
        return new PoolSnapshotData(
                proto.getPoolId(),
                proto.getRaceId(),
                "UNKNOWN",
                fromMoney(proto.hasGrossTotal() ? proto.getGrossTotal() : null),
                fromMoney(proto.hasNetTotal() ? proto.getNetTotal() : null),
                proto.getSelectionTotalsMap()
                        .entrySet()
                        .stream()
                        .collect(java.util.stream.Collectors.toMap(
                                java.util.Map.Entry::getKey,
                                e -> fromMoney(e.getValue())
                        )),
                proto.getState(),
                fromTimestamp(proto.getSnapshotAt()),
                proto.getTotalBets(),
                null,
                java.math.BigDecimal.ZERO
        );
    }

    private RaceResultPublishedData fromRaceResult(RaceResultPublished proto) {
        java.util.List<RaceRunnerResult> placings = proto.getPlacingsList().stream()
                .map(this::fromRunnerResult)
                .toList();
        return new RaceResultPublishedData(
                proto.getRaceId(),
                placings,
                proto.getScratchedRunnersList(),
                fromTimestamp(proto.getPublishedAt()),
                proto.getRuleVersion()
        );
    }

    private DividendDeclaredData fromDividendDeclared(DividendDeclared proto) {
        return new DividendDeclaredData(
                proto.getPoolId(),
                proto.getRaceId(),
                fromTimestamp(proto.getDeclaredAt()),
                proto.getDividendsMap().entrySet().stream()
                        .collect(java.util.stream.Collectors.toMap(
                                java.util.Map.Entry::getKey,
                                e -> fromMoney(e.getValue())))
                        ,
                proto.getRuleVersion(),
                proto.getRoundingMode(),
                null,
                java.math.BigDecimal.ZERO,
                false,
                proto.getResultVersion() > 0 ? proto.getResultVersion() : 1,
                proto.getDividendVersion() > 0 ? proto.getDividendVersion() : 1,
                proto.getPreviousDividendVersion()
        );
    }

    private BetPlacedData fromBetPlaced(BetPlaced proto) {
        String currency = proto.hasStakeAmount() ? proto.getStakeAmount().getCurrencyCode() : null;
        return new BetPlacedData(
                proto.hasBet() ? proto.getBet().getTicketId() : null,
                proto.hasBet() ? proto.getBet().getBetId() : null,
                emptyToNull(proto.getAccountId()),
                emptyToNull(proto.getPoolId()),
                proto.hasSelection() ? fromSelection(proto.getSelection()) : null,
                proto.hasStakeAmount() ? fromMoney(proto.getStakeAmount()) : null,
                emptyToNull(currency),
                fromChannel(proto.getChannel()),
                emptyToNull(proto.getStatus()),
                proto.hasPlacedAt() ? fromTimestamp(proto.getPlacedAt()) : null
        );
    }

    private BetRegisteredData fromBetRegistered(BetRegistered proto) {
        String currency = proto.hasStakeAmount() ? proto.getStakeAmount().getCurrencyCode() : null;
        return new BetRegisteredData(
                proto.hasBet() ? proto.getBet().getBetId() : null,
                proto.hasBet() ? proto.getBet().getTicketId() : null,
                proto.getPoolId(),
                emptyToNull(proto.getAccountId()),
                proto.hasStakeAmount() ? fromMoney(proto.getStakeAmount()) : null,
                proto.getSelectionIndex(),
                proto.hasPoolTotal() ? fromMoney(proto.getPoolTotal()) : BigDecimal.ZERO,
                proto.hasSelectionTotal() ? fromMoney(proto.getSelectionTotal()) : BigDecimal.ZERO,
                emptyToNull(currency),
                proto.hasRegisteredAt() ? fromTimestamp(proto.getRegisteredAt()) : Instant.EPOCH
        );
    }

    private PoolRegistrationRequestedData fromPoolRegisterRequested(PoolRegisterRequested proto) {
        List<BetSelection> selections = new ArrayList<>();
        proto.getSelectionsList().forEach(mask -> selections.add(fromSelection(mask)));
        String currency = proto.hasTotalStake() ? proto.getTotalStake().getCurrencyCode() : "HKD";
        return new PoolRegistrationRequestedData(
                proto.getTicketId(),
                proto.hasBet() ? proto.getBet().getBetId() : null,
                proto.getAccountId(),
                proto.getPoolId(),
                emptyToNull(proto.getRaceId()),
                parsePoolType(proto.getProductType()),
                selections,
                proto.hasUnitPrice() ? fromMoney(proto.getUnitPrice()) : BigDecimal.ONE,
                parseBetUnit(proto.getBetUnit()),
                proto.getCombinationsCount() > 0 ? proto.getCombinationsCount() : 1,
                proto.hasTotalStake() ? fromMoney(proto.getTotalStake()) : BigDecimal.ONE,
                fromChannel(proto.getChannel()),
                currency,
                proto.hasRequestedAt() ? fromTimestamp(proto.getRequestedAt()) : Instant.EPOCH
        );
    }

    private RaceClosedData fromRaceClosed(RaceClosed proto) {
        return new RaceClosedData(
                proto.getRaceId(),
                proto.getPoolIdsList(),
                proto.hasClosedAt() ? fromTimestamp(proto.getClosedAt()) : null,
                emptyToNull(proto.getClosureReason()) == null ? "UNKNOWN" : proto.getClosureReason()
        );
    }

    private WalletDebitedData fromWalletDebited(WalletDebited proto) {
        String currency = proto.hasAmount() ? proto.getAmount().getCurrencyCode() : null;
        return new WalletDebitedData(
                proto.getWalletId(),
                emptyToNull(proto.getAccountId()),
                emptyToNull(proto.getTransactionId()),
                proto.hasAmount() ? fromMoney(proto.getAmount()) : null,
                proto.hasBalanceAfter() ? fromMoney(proto.getBalanceAfter()) : null,
                emptyToNull(currency),
                proto.getReferenceId(),
                proto.hasOccurredAt() ? fromTimestamp(proto.getOccurredAt()) : null
        );
    }

    private WalletDebitRequestedData fromWalletDebitRequested(WalletDebitRequested proto) {
        String currency = proto.hasAmount() ? proto.getAmount().getCurrencyCode() : null;
        return new WalletDebitRequestedData(
                proto.getRequestId(),
                proto.getWalletId(),
                proto.getAccountId(),
                proto.hasAmount() ? fromMoney(proto.getAmount()) : null,
                emptyToNull(currency),
                proto.getReferenceId(),
                proto.getReasonCode(),
                proto.hasRequestedAt() ? fromTimestamp(proto.getRequestedAt()) : Instant.EPOCH,
                emptyToNull(proto.getCorrelationId())
        );
    }

    private WalletCreditRequestedData fromWalletCreditRequested(WalletCreditRequested proto) {
        String currency = proto.hasAmount() ? proto.getAmount().getCurrencyCode() : null;
        return new WalletCreditRequestedData(
                proto.getRequestId(),
                emptyToNull(proto.getWalletId()),
                emptyToNull(proto.getAccountId()),
                proto.hasAmount() ? fromMoney(proto.getAmount()) : null,
                emptyToNull(currency),
                proto.getReferenceId(),
                proto.getReasonCode(),
                proto.hasRequestedAt() ? fromTimestamp(proto.getRequestedAt()) : Instant.EPOCH,
                emptyToNull(proto.getCorrelationId())
        );
    }

    private WalletRefundRequestedData fromWalletRefundRequested(WalletRefundRequested proto) {
        String currency = proto.hasAmount() ? proto.getAmount().getCurrencyCode() : null;
        return new WalletRefundRequestedData(
                proto.getRequestId(),
                emptyToNull(proto.getWalletId()),
                emptyToNull(proto.getAccountId()),
                proto.hasAmount() ? fromMoney(proto.getAmount()) : null,
                emptyToNull(currency),
                proto.getReferenceId(),
                proto.getReasonCode(),
                proto.hasRequestedAt() ? fromTimestamp(proto.getRequestedAt()) : Instant.EPOCH,
                emptyToNull(proto.getCorrelationId())
        );
    }

    private WalletDebitFailedData fromWalletDebitFailed(WalletDebitFailed proto) {
        return new WalletDebitFailedData(
                proto.getWalletId(),
                proto.hasAmount() ? fromMoney(proto.getAmount()) : null,
                proto.getReferenceId(),
                proto.getReason()
        );
    }

    private WalletRefundedData fromWalletRefunded(WalletRefunded proto) {
        String currency = proto.hasAmount() ? proto.getAmount().getCurrencyCode() : null;
        return new WalletRefundedData(
                proto.getWalletId(),
                emptyToNull(proto.getAccountId()),
                emptyToNull(proto.getTransactionId()),
                proto.hasAmount() ? fromMoney(proto.getAmount()) : null,
                proto.hasBalanceAfter() ? fromMoney(proto.getBalanceAfter()) : null,
                emptyToNull(currency),
                proto.getReferenceId(),
                emptyToNull(proto.getReasonCode()),
                proto.hasOccurredAt() ? fromTimestamp(proto.getOccurredAt()) : null
        );
    }

    private BetAdjustmentComputedData fromBetAdjustmentComputed(BetAdjustmentComputed proto) {
        String currency = proto.hasDelta()
                ? proto.getDelta().getCurrencyCode()
                : proto.hasNewPayout()
                ? proto.getNewPayout().getCurrencyCode()
                : proto.hasOldPayout()
                ? proto.getOldPayout().getCurrencyCode()
                : null;
        return new BetAdjustmentComputedData(
                proto.getBetId(),
                emptyToNull(proto.getTicketId()),
                emptyToNull(proto.getAccountId()),
                proto.getRaceId(),
                proto.getPoolId(),
                proto.getFromDividendVersion(),
                proto.getToDividendVersion(),
                proto.hasOldPayout() ? fromMoney(proto.getOldPayout()) : BigDecimal.ZERO,
                proto.hasNewPayout() ? fromMoney(proto.getNewPayout()) : BigDecimal.ZERO,
                proto.hasDelta() ? fromMoney(proto.getDelta()) : BigDecimal.ZERO,
                fromAdjustmentReason(proto.getReason()),
                proto.hasOccurredAt() ? fromTimestamp(proto.getOccurredAt()) : Instant.EPOCH,
                emptyToNull(currency),
                emptyToNull(proto.getPayoutChannel()),
                emptyToNull(proto.getBettorFinality())
        );
    }

    private RaceRunnerResult fromRunnerResult(RaceRunnerResultOrBuilder proto) {
        return new RaceRunnerResult(
                proto.getPosition(),
                proto.getRunnerNumber(),
                proto.getDeadHeat()
        );
    }

    private Timestamp toTimestamp(Instant instant) {
        return Timestamp.newBuilder()
                .setSeconds(instant.getEpochSecond())
                .setNanos(instant.getNano())
                .build();
    }

    private Instant fromTimestamp(Timestamp ts) {
        return Instant.ofEpochSecond(ts.getSeconds(), ts.getNanos());
    }

    private java.math.BigDecimal fromMoney(Money money) {
        if (money == null) {
            return java.math.BigDecimal.ZERO;
        }
        java.math.BigDecimal units = java.math.BigDecimal.valueOf(money.getUnits());
        java.math.BigDecimal nanos = java.math.BigDecimal.valueOf(money.getNanos(), 9);
        return units.add(nanos);
    }

    private BetSelection fromSelection(com.zero.selection.v1.BetSelectionMask proto) {
        BetPoolType poolType = switch (proto.getPoolType()) {
            case POOL_WIN -> BetPoolType.WIN;
            case POOL_PLACE -> BetPoolType.PLACE;
            case POOL_FORECAST -> BetPoolType.FORECAST;
            case POOL_PLACE_FORECAST -> BetPoolType.PLACE_FORECAST;
            case POOL_TIERCE -> BetPoolType.TIERCE;
            case POOL_TRIO -> BetPoolType.TRIO;
            case POOL_QUADRO -> BetPoolType.QUADRO;
            case POOL_QUARTET -> BetPoolType.QUARTET;
            case POOL_TRIPLE_TRIO -> BetPoolType.TRIPLE_TRIO;
            case POOL_ROLL_WIN -> BetPoolType.ROLL_WIN;
            default -> BetPoolType.WIN;
        };
        SelectionFormat selectionFormat = switch (proto.getSelectionFormat()) {
            case SELECTION_BOX -> SelectionFormat.BOX;
            case SELECTION_BANKER -> SelectionFormat.BANKER;
            case SELECTION_DOUBLE_BANKER -> SelectionFormat.DOUBLE_BANKER;
            case SELECTION_SYSTEM -> SelectionFormat.SYSTEM;
            default -> SelectionFormat.SIMPLE;
        };
        Map<String, String> metadata = new LinkedHashMap<>();
        int size = Math.min(proto.getMetadataKeysCount(), proto.getMetadataValuesCount());
        for (int i = 0; i < size; i++) {
            metadata.put(proto.getMetadataKeys(i), proto.getMetadataValues(i));
        }
        List<Long> masks = new ArrayList<>(proto.getPlaceMasksList());
        Integer lineCount = proto.getLineCount() > 0 ? proto.getLineCount() : null;
        return new BetSelection(poolType, selectionFormat, masks, lineCount, metadata);
    }

    private String fromChannel(com.zero.common.v1.Channel channel) {
        return channel == com.zero.common.v1.Channel.CHANNEL_UNSPECIFIED ? null : channel.name();
    }

    private BetAdjustmentReason fromAdjustmentReason(BetAdjustmentComputed.AdjustmentReason reason) {
        return switch (reason) {
            case RESULT_RECTIFIED -> BetAdjustmentReason.RESULT_RECTIFIED;
            case OTHER -> BetAdjustmentReason.OTHER;
            case ADJUSTMENT_REASON_UNSPECIFIED, UNRECOGNIZED -> BetAdjustmentReason.OTHER;
        };
    }

    private BetPoolType parsePoolType(String value) {
        if (value == null || value.isBlank()) {
            return BetPoolType.WIN;
        }
        try {
            return BetPoolType.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return BetPoolType.WIN;
        }
    }

    private BigDecimal parseBetUnit(String value) {
        if (value == null || value.isBlank()) {
            return BigDecimal.ONE;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            return BigDecimal.ONE;
        }
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private void addAttribute(EventMetadata.Builder builder, String key, String value) {
        if (key != null && value != null) {
            builder.addAttributes(Attribute.newBuilder().setKey(key).setValue(value).build());
        }
    }

    private Map<String, String> toAttributesMap(EventMetadata metadata) {
        Map<String, String> attributes = new LinkedHashMap<>();
        metadata.getAttributesList().forEach(attr -> attributes.put(attr.getKey(), attr.getValue()));
        return attributes;
    }

    private void maybeSet(String value, java.util.function.Consumer<String> consumer) {
        if (value != null) {
            consumer.accept(value);
        }
    }
}
