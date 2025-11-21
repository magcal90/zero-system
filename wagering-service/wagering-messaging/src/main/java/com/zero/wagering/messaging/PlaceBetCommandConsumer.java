package com.zero.wagering.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.Any;
import com.google.protobuf.Timestamp;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.messaging.command.PlaceBetCommandMessage;
import com.zero.wagering.messaging.command.PlaceBetCommandMessageMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Consumes asynchronous place-bet commands delivered over Kafka.
 */
@Component
class PlaceBetCommandConsumer {

    private static final Logger log = LoggerFactory.getLogger(PlaceBetCommandConsumer.class);
    private static final String EVENT_TYPE_PLACE_BET = "wagering.place-bet.request.v1";
    private static final TypeReference<EventEnvelope<PlaceBetCommandMessage>> TYPE =
            new TypeReference<>() { };

    private final ObjectMapper objectMapper;
    private final PlaceBetApplicationService placeBetApplicationService;

    PlaceBetCommandConsumer(ObjectMapper objectMapper,
                            PlaceBetApplicationService placeBetApplicationService) {
        this.objectMapper = objectMapper;
        this.placeBetApplicationService = placeBetApplicationService;
    }

    private static final String COMMAND_TOPIC = "zero.wagering.cmd.v1";

    @KafkaListener(topics = COMMAND_TOPIC, groupId = "wagering-place-bet")
    public void onMessage(@Payload byte[] message, ConsumerRecord<String, byte[]> record) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(message);
            String eventType = proto.getMetadata().getEventType();
            if (!EVENT_TYPE_PLACE_BET.equals(eventType)) {
                log.debug("Ignoring event type {} on topic {}", eventType, record.topic());
                return;
            }
            if (!proto.getPayload().is(com.zero.wagering.v1.PlaceBetCommand.class)) {
                log.error("Unsupported payload type for place-bet command on topic {}", record.topic());
                return;
            }
            com.zero.wagering.v1.PlaceBetCommand commandPayload =
                    proto.getPayload().unpack(com.zero.wagering.v1.PlaceBetCommand.class);
            EventEnvelope<PlaceBetCommandMessage> envelope = toEnvelope(commandPayload);
            com.zero.wagering.domain.application.service.PlaceBetCommand command = PlaceBetCommandMessageMapper.toDomain(envelope.payload());
            placeBetApplicationService.placeBet(command);
        } catch (RuntimeException ex) {
            log.error("Failed to process place-bet command on topic {} partition {} offset {}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to process place-bet command on topic {} partition {} offset {}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw new IllegalStateException("Unable to process place bet command", ex);
        }
    }

    static com.zero.events.common.v1.EventEnvelope buildProtoEnvelope(String eventId,
                                                                      PlaceBetCommandMessage payload,
                                                                      ObjectMapper mapper) {
        com.zero.wagering.v1.PlaceBetCommand commandProto = toProto(payload);
        Any anyPayload = Any.pack(commandProto);
        return com.zero.events.common.v1.EventEnvelope.newBuilder()
                .setMetadata(com.zero.events.common.v1.EventMetadata.newBuilder()
                        .setEventId(eventId)
                        .setEventType(EVENT_TYPE_PLACE_BET)
                        .setEventVersion("v1")
                        .setOccurredAt(Timestamp.newBuilder()
                                .setSeconds(Instant.now().getEpochSecond())
                                .setNanos(Instant.now().getNano())
                                .build())
                        .setCorrelationId("corr-" + eventId)
                        .setSource("wagering-service")
                        .build())
                .setPayload(anyPayload)
                .build();
    }

    private static com.zero.wagering.v1.PlaceBetCommand toProto(PlaceBetCommandMessage message) {
        com.zero.wagering.v1.PlaceBetCommand.Builder builder = com.zero.wagering.v1.PlaceBetCommand.newBuilder()
                .setTicketId(defaultString(message.ticketId()))
                .setRequestId(defaultString(message.requestId()))
                .setCorrelationId(defaultString(message.correlationId()))
                .setAccountId(defaultString(message.accountId()))
                .setChannel(defaultString(message.channel()))
                .setCurrency(defaultString(message.currency()));

        if (message.bets() != null) {
            message.bets().forEach(bet -> builder.addBets(toProto(bet)));
        }
        return builder.build();
    }

    private static com.zero.wagering.v1.PlaceBetCommand.BetEntry toProto(PlaceBetCommandMessage.BetEntryMessage bet) {
        com.zero.wagering.v1.PlaceBetCommand.BetEntry.Builder builder =
                com.zero.wagering.v1.PlaceBetCommand.BetEntry.newBuilder()
                        .setBetId(defaultString(bet.betId()))
                        .setPoolId(defaultString(bet.poolId()))
                        .setCombinationsCount(bet.combinationsCount() != null ? bet.combinationsCount() : 0);

        if (bet.betUnit() != null) {
            builder.setBetUnit(toMoney(bet.betUnit()));
        }
        if (bet.baseStake() != null) {
            builder.setBaseStake(toMoney(bet.baseStake()));
        }
        if (bet.totalStake() != null) {
            builder.setTotalStake(toMoney(bet.totalStake()));
        }
        if (bet.selection() != null) {
            builder.setSelection(toSelection(bet.selection()));
        }
        return builder.build();
    }

    private static com.zero.selection.v1.BetSelectionMask toSelection(PlaceBetCommandMessage.BetSelectionMessage selection) {
        com.zero.selection.v1.BetSelectionMask.Builder builder = com.zero.selection.v1.BetSelectionMask.newBuilder()
                .setPoolType(selection.poolType() != null ? com.zero.selection.v1.PoolType.valueOf("POOL_" + selection.poolType()) : com.zero.selection.v1.PoolType.POOL_TYPE_UNSPECIFIED)
                .setSelectionFormat(selection.selectionFormat() != null ? com.zero.selection.v1.SelectionFormat.valueOf("SELECTION_" + selection.selectionFormat()) : com.zero.selection.v1.SelectionFormat.SELECTION_FORMAT_UNSPECIFIED);
        if (selection.placeMasks() != null) {
            builder.addAllPlaceMasks(selection.placeMasks());
        }
        if (selection.lineCount() != null) {
            builder.setLineCount(selection.lineCount());
        }
        if (selection.metadata() != null && !selection.metadata().isEmpty()) {
            selection.metadata().forEach((k, v) -> {
                builder.addMetadataKeys(k);
                builder.addMetadataValues(v == null ? "" : v.toString());
            });
        }
        return builder.build();
    }

    private static com.google.type.Money toMoney(java.math.BigDecimal value) {
        if (value == null) {
            return null;
        }
        long units = value.longValue();
        int nanos = value.subtract(java.math.BigDecimal.valueOf(units))
                .movePointRight(9)
                .intValue();
        return com.google.type.Money.newBuilder()
                .setUnits(units)
                .setNanos(nanos)
                .build();
    }

    private static String defaultString(String value) {
        return value == null ? "" : value;
    }

    private static EventEnvelope<PlaceBetCommandMessage> toEnvelope(com.zero.wagering.v1.PlaceBetCommand commandProto) {
        PlaceBetCommandMessage payload = new PlaceBetCommandMessage(
                nullIfBlank(commandProto.getTicketId()),
                nullIfBlank(commandProto.getRequestId()),
                nullIfBlank(commandProto.getCorrelationId()),
                commandProto.getAccountId(),
                commandProto.getChannel(),
                commandProto.getCurrency(),
                commandProto.getBetsList().stream()
                        .map(PlaceBetCommandConsumer::toMessage)
                        .toList()
        );
        return new EventEnvelope<>(
                commandProto.getRequestId().isBlank() ? java.util.UUID.randomUUID().toString() : commandProto.getRequestId(),
                EVENT_TYPE_PLACE_BET,
                "v1",
                Instant.now(),
                commandProto.getCorrelationId().isBlank() ? commandProto.getRequestId() : commandProto.getCorrelationId(),
                "wagering-command",
                payload
        );
    }

    private static PlaceBetCommandMessage.BetEntryMessage toMessage(com.zero.wagering.v1.PlaceBetCommand.BetEntry proto) {
        PlaceBetCommandMessage.BetSelectionMessage selection = new PlaceBetCommandMessage.BetSelectionMessage(
                selectionPoolType(proto.getSelection().getPoolType()),
                selectionFormat(proto.getSelection().getSelectionFormat()),
                proto.getSelection().getPlaceMasksList(),
                proto.getSelection().getLineCount(),
                mergeMetadata(proto.getSelection())
        );
        return new PlaceBetCommandMessage.BetEntryMessage(
                nullIfBlank(proto.getBetId()),
                proto.getPoolId(),
                fromMoney(proto.hasBetUnit() ? proto.getBetUnit() : null),
                fromMoney(proto.hasBaseStake() ? proto.getBaseStake() : null),
                proto.getCombinationsCount(),
                fromMoney(proto.hasTotalStake() ? proto.getTotalStake() : null),
                selection
        );
    }

    private static Map<String, Object> mergeMetadata(com.zero.selection.v1.BetSelectionMask selection) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        for (int i = 0; i < selection.getMetadataKeysCount(); i++) {
            String key = selection.getMetadataKeys(i);
            String value = i < selection.getMetadataValuesCount() ? selection.getMetadataValues(i) : "";
            metadata.put(key, value);
        }
        return metadata;
    }

    private static com.zero.common.domain.bets.BetPoolType selectionPoolType(com.zero.selection.v1.PoolType poolType) {
        try {
            return com.zero.common.domain.bets.BetPoolType.valueOf(poolType.name().replace("POOL_", ""));
        } catch (IllegalArgumentException ex) {
            return com.zero.common.domain.bets.BetPoolType.WIN;
        }
    }

    private static com.zero.common.domain.bets.SelectionFormat selectionFormat(com.zero.selection.v1.SelectionFormat format) {
        try {
            return com.zero.common.domain.bets.SelectionFormat.valueOf(format.name().replace("SELECTION_", ""));
        } catch (IllegalArgumentException ex) {
            return com.zero.common.domain.bets.SelectionFormat.SIMPLE;
        }
    }

    private static java.math.BigDecimal fromMoney(com.google.type.Money money) {
        if (money == null) {
            return null;
        }
        java.math.BigDecimal units = java.math.BigDecimal.valueOf(money.getUnits());
        java.math.BigDecimal nanos = java.math.BigDecimal.valueOf(money.getNanos(), 9);
        return units.add(nanos);
    }

    private static String nullIfBlank(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
