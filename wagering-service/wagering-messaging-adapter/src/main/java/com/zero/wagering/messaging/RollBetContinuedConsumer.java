package com.zero.wagering.messaging;

import tools.jackson.databind.JsonNode;
import tools.jackson.core.type.TypeReference;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.wagering.domain.application.service.RollBetContinuationCommand;
import com.zero.wagering.domain.application.service.RollBetReinvestmentService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
class RollBetContinuedConsumer {

    private static final Logger log = LoggerFactory.getLogger(RollBetContinuedConsumer.class);
    private static final String EVENT_TYPE = "roll-bet.continued.v1";
    private static final TypeReference<EventEnvelope<Map<String, Object>>> TYPE = new TypeReference<>() { };

    private final JsonEventEnvelopeReader jsonEnvelopeReader;
    private final RollBetReinvestmentService reinvestmentService;

    RollBetContinuedConsumer(JsonEventEnvelopeReader jsonEnvelopeReader,
                             RollBetReinvestmentService reinvestmentService) {
        this.jsonEnvelopeReader = jsonEnvelopeReader;
        this.reinvestmentService = reinvestmentService;
    }

    @KafkaListener(topics = KafkaTopics.ORCHESTRATOR_EVENTS, groupId = "wagering-roll-bet-continued")
    public void onMessage(@Payload byte[] payload, ConsumerRecord<String, byte[]> record) {
        try {
            EventEnvelope<Map<String, Object>> envelope = jsonEnvelopeReader.fromJson(payload, TYPE);
            if (!EVENT_TYPE.equals(envelope.eventType())) {
                return;
            }
            int toLeg = positiveInt(envelope.payload().get("toLeg"));
            // toLeg=1 is the workflow bootstrap continuation; reinvestment must only place subsequent legs.
            if (toLeg <= 1) {
                log.debug("Ignoring bootstrap roll-bet continuation for rollBetId={} toLeg={}",
                        envelope.correlationId(), toLeg);
                return;
            }
            RollBetContinuationCommand command = toCommand(envelope.correlationId(), envelope.payload(), toLeg);
            if (command.toLeg() > command.totalLegs()) {
                throw new IllegalArgumentException("Invalid roll-bet continuation: toLeg exceeds totalLegs");
            }
            reinvestmentService.continueRollBet(command);
        } catch (Exception ex) {
            log.error("Failed to process roll-bet continued event on topic {} partition {} offset {}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw new IllegalStateException("Unable to process roll-bet continued event", ex);
        }
    }

    private RollBetContinuationCommand toCommand(String correlationId, Map<String, Object> payload, int toLeg) {
        String rollBetId = string(payload.getOrDefault("rollBetId", correlationId));
        int totalLegs = positiveInt(payload.getOrDefault("totalLegs", toLeg));
        String poolId = string(payload.get("poolId"));
        String accountId = string(payload.get("accountId"));
        String channel = string(payload.get("channel"));
        String currency = string(payload.get("currency"));
        String selectionFormat = string(payload.get("selectionFormat"));
        List<Long> placeMasks = placeMasks(payload.get("placeMasks"));
        Integer lineCount = nullablePositiveInt(payload.get("lineCount"));
        BigDecimal stakeAmount = money(payload.get("stake"));

        return new RollBetContinuationCommand(
                rollBetId,
                toLeg,
                totalLegs,
                poolId,
                accountId,
                channel,
                currency,
                selectionFormat,
                placeMasks,
                lineCount,
                stakeAmount
        );
    }

    private String string(Object value) {
        if (value == null) {
            return null;
        }
        String resolved = value.toString().trim();
        return resolved.isEmpty() ? null : resolved;
    }

    private int positiveInt(Object value) {
        Integer parsed = nullablePositiveInt(value);
        if (parsed == null) {
            throw new IllegalArgumentException("Missing positive integer value");
        }
        return parsed;
    }

    private Integer nullablePositiveInt(Object value) {
        if (value instanceof Number number && number.intValue() > 0) {
            return number.intValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            int parsed = Integer.parseInt(str);
            return parsed > 0 ? parsed : null;
        }
        return null;
    }

    private List<Long> placeMasks(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        return list.stream()
                .map(this::toLong)
                .filter(Objects::nonNull)
                .toList();
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            return Long.decode(str.trim());
        }
        return null;
    }

    private BigDecimal money(Object value) {
        if (value instanceof JsonNode node) {
            if (node.isNumber()) {
                return node.decimalValue();
            }
            String text = node.stringValue();
            if (text != null && !text.isBlank()) {
                return new BigDecimal(text);
            }
            if (node.isObject()) {
                BigDecimal amount = BigDecimal.ZERO;
                JsonNode unitsNode = node.get("units");
                JsonNode nanosNode = node.get("nanos");
                if (unitsNode != null && unitsNode.isNumber()) {
                    amount = BigDecimal.valueOf(unitsNode.longValue());
                }
                if (nanosNode != null && nanosNode.isNumber()) {
                    amount = amount.add(BigDecimal.valueOf(nanosNode.longValue(), 9));
                }
                return amount;
            }
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof String str && !str.isBlank()) {
            return new BigDecimal(str);
        }
        if (value instanceof Map<?, ?> map) {
            Object units = map.get("units");
            Object nanos = map.get("nanos");
            BigDecimal amount = BigDecimal.ZERO;
            if (units instanceof Number unitNumber) {
                amount = BigDecimal.valueOf(unitNumber.longValue());
            }
            if (nanos instanceof Number nanosNumber) {
                amount = amount.add(BigDecimal.valueOf(nanosNumber.longValue(), 9));
            }
            return amount;
        }
        return BigDecimal.ZERO;
    }
}
