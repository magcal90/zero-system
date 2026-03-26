package com.zero.orchestrator.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JavaType;
import com.zero.common.application.identity.IdentifierCompat;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.orchestrator.application.port.in.command.LegSettledCommand;
import com.zero.orchestrator.application.port.in.command.StartWorkflowCommand;
import com.zero.orchestrator.application.service.WorkflowMetricsRecorder;
import com.zero.orchestrator.application.service.WorkflowService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Component
public class KafkaWorkflowListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaWorkflowListener.class);
    private static final String EVENT_TYPE_ROLL_BET_PLACED = "roll-bet.placed.v1";
    private static final String EVENT_TYPE_ROLL_BET_PLACED_LEGACY = "roll-bet-placed";
    private static final String EVENT_TYPE_LEG_SETTLED = "leg.settled.v1";
    private static final String EVENT_TYPE_LEG_SETTLED_LEGACY = "leg.settled";
    private static final String SOURCE_TOPIC_WAGERING = KafkaTopics.WAGERING_EVENTS;
    private static final String SOURCE_TOPIC_SETTLEMENT = KafkaTopics.SETTLEMENT_EVENTS;

    private final ObjectMapper objectMapper;
    private final WorkflowService workflowService;
    private final WorkflowEventDeadLetterPublisher deadLetterPublisher;
    private final WorkflowMetricsRecorder metricsRecorder;

    @Autowired
    public KafkaWorkflowListener(ObjectMapper objectMapper,
                                 WorkflowService workflowService,
                                 WorkflowEventDeadLetterPublisher deadLetterPublisher,
                                 WorkflowMetricsRecorder metricsRecorder) {
        this.objectMapper = objectMapper;
        this.workflowService = workflowService;
        this.deadLetterPublisher = deadLetterPublisher;
        this.metricsRecorder = Objects.requireNonNull(metricsRecorder, "metricsRecorder must not be null");
    }

    public KafkaWorkflowListener(ObjectMapper objectMapper,
                                 WorkflowService workflowService,
                                 WorkflowEventDeadLetterPublisher deadLetterPublisher) {
        this(objectMapper, workflowService, deadLetterPublisher, WorkflowMetricsRecorder.NOOP);
    }

    @KafkaListener(topics = SOURCE_TOPIC_WAGERING, groupId = "orchestrator-service")
    public void consumeWagering(@Payload String message, ConsumerRecord<String, String> record) {
        consume(message, record, SOURCE_TOPIC_WAGERING);
    }

    @KafkaListener(topics = SOURCE_TOPIC_SETTLEMENT, groupId = "orchestrator-service")
    public void consumeSettlement(@Payload String message, ConsumerRecord<String, String> record) {
        consume(message, record, SOURCE_TOPIC_SETTLEMENT);
    }

    private void consume(String message, ConsumerRecord<String, String> record, String expectedTopic) {
        String eventType = "unknown";
        String correlationId = "unknown";
        try {
            EventEnvelope<Map<String, Object>> envelope = readEnvelope(message);
            validateEnvelope(envelope, record.topic(), expectedTopic);
            eventType = envelope.eventType();
            correlationId = envelope.correlationId();
            if (supportsRollBetPlaced(envelope.eventType())) {
                if (EVENT_TYPE_ROLL_BET_PLACED_LEGACY.equals(envelope.eventType())) {
                    log.warn("Received legacy eventType {}. Canonical is {}", EVENT_TYPE_ROLL_BET_PLACED_LEGACY,
                            EVENT_TYPE_ROLL_BET_PLACED);
                }
                StartWorkflowCommand command = handleRollBetPlaced(envelope.payload(), envelope.occurredAt());
                metricsRecorder.recordInboundEvent(record.topic(), envelope.eventType(), "processed");
                log.info("Workflow event processed topic={} eventType={} correlationId={} workflowId={} betId={} legs={}",
                        record.topic(), envelope.eventType(), envelope.correlationId(), command.workflowId(),
                        command.betId(), command.totalLegs());
                return;
            }
            if (supportsLegSettled(envelope.eventType())) {
                if (EVENT_TYPE_LEG_SETTLED_LEGACY.equals(envelope.eventType())) {
                    log.warn("Received legacy eventType {}. Canonical is {}", EVENT_TYPE_LEG_SETTLED_LEGACY,
                            EVENT_TYPE_LEG_SETTLED);
                }
                LegSettledCommand command = handleLegSettled(envelope.payload(), envelope.occurredAt());
                metricsRecorder.recordInboundEvent(record.topic(), envelope.eventType(), "processed");
                log.info("Workflow event processed topic={} eventType={} correlationId={} workflowId={} betId={} legNumber={} finalLeg={}",
                        record.topic(), envelope.eventType(), envelope.correlationId(), command.workflowId(),
                        command.betId(), command.legNumber(), command.finalLeg());
                return;
            }
            metricsRecorder.recordInboundEvent(record.topic(), envelope.eventType(), "ignored");
            log.debug("Ignoring event type {} on topic {}", envelope.eventType(), record.topic());
        } catch (JsonProcessingException e) {
            deadLetterPublisher.publish(message, record, "DESERIALIZATION_ERROR", e);
            metricsRecorder.recordInboundEvent(record.topic(), eventType, "deserialization_error");
            metricsRecorder.recordDeadLetter(record.topic(), "DESERIALIZATION_ERROR");
            log.error("Failed to deserialize orchestrator event from {}: {}", record.topic(), e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            deadLetterPublisher.publish(message, record, "VALIDATION_ERROR", e);
            metricsRecorder.recordInboundEvent(record.topic(), eventType, "validation_error");
            metricsRecorder.recordDeadLetter(record.topic(), "VALIDATION_ERROR");
            log.error("Rejected orchestrator event from {} eventType={} correlationId={}: {}",
                    record.topic(), eventType, correlationId, e.getMessage(), e);
        } catch (Exception e) {
            deadLetterPublisher.publish(message, record, "PROCESSING_ERROR", e);
            metricsRecorder.recordInboundEvent(record.topic(), eventType, "processing_error");
            metricsRecorder.recordDeadLetter(record.topic(), "PROCESSING_ERROR");
            log.error("Failed to process orchestrator event topic={} eventType={} correlationId={}: {}",
                    record.topic(), eventType, correlationId, e.getMessage(), e);
        }
    }

    private EventEnvelope<Map<String, Object>> readEnvelope(String message) throws JsonProcessingException {
        JsonNode root = objectMapper.readTree(message);
        JsonNode candidate = unwrapEnvelopeNode(root);
        JavaType envelopeType = objectMapper.getTypeFactory()
                .constructParametricType(EventEnvelope.class, Map.class);
        return objectMapper.convertValue(candidate, envelopeType);
    }

    private JsonNode unwrapEnvelopeNode(JsonNode root) {
        if (root == null || root.isNull()) {
            return root;
        }
        JsonNode candidate = root;
        if (root.has("schema") && root.has("payload") && root.get("payload").isObject()) {
            candidate = root.get("payload");
        }
        if (!candidate.has("eventType")
                && candidate.has("payload")
                && candidate.get("payload").isObject()
                && candidate.get("payload").has("eventType")) {
            candidate = candidate.get("payload");
        }
        return candidate;
    }

    private void validateEnvelope(EventEnvelope<Map<String, Object>> envelope, String topic, String expectedTopic) {
        requireNonBlank(envelope.eventId(), "eventId");
        requireNonBlank(envelope.eventType(), "eventType");
        requireNonBlank(envelope.eventVersion(), "eventVersion");
        requireNonBlank(envelope.source(), "source");
        requireNonBlank(envelope.correlationId(), "correlationId");
        Objects.requireNonNull(envelope.occurredAt(), "occurredAt must not be null");
        Objects.requireNonNull(envelope.producedAt(), "producedAt must not be null");
        Objects.requireNonNull(envelope.payload(), "payload must not be null");
        if (!"v1".equals(envelope.eventVersion())) {
            throw new IllegalArgumentException("Unsupported roll-bet envelope version: " + envelope.eventVersion());
        }
        if (!expectedTopic.equals(topic)) {
            throw new IllegalArgumentException("Unexpected topic for envelope: " + topic);
        }
    }

    private void requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }

    private boolean supportsRollBetPlaced(String eventType) {
        return EVENT_TYPE_ROLL_BET_PLACED.equals(eventType)
                || EVENT_TYPE_ROLL_BET_PLACED_LEGACY.equals(eventType);
    }

    private boolean supportsLegSettled(String eventType) {
        return EVENT_TYPE_LEG_SETTLED.equals(eventType)
                || EVENT_TYPE_LEG_SETTLED_LEGACY.equals(eventType);
    }

    private StartWorkflowCommand handleRollBetPlaced(Map<String, Object> payload, Instant occurredAt) {
        UUID workflowId = requiredUuid(payload, "rollBetId", "roll_bet_id");
        UUID betId = requiredUuid(payload, "betId", "bet_id");
        int totalLegs = legCount(payload.get("legs"), payload.get("totalLegs"));
        String accountId = requiredString(payload, "accountId", "account_id");
        Map<Integer, String> legPoolIds = legPoolIds(payload.get("legs"));
        ensureCompleteLegPoolMappings(legPoolIds, totalLegs);
        BigDecimal initialStake = money(payload.getOrDefault("initialStake", payload.get("initial_stake")));
        String currency = currency(payload.getOrDefault("initialStake", payload.get("initial_stake")));
        String channel = string(payload.get("channel"));
        String selectionFormat = stringOrDefault(payload.get("selectionFormat"), "SIMPLE");
        List<Long> placeMasks = placeMasks(payload.get("placeMasks"));
        Integer lineCount = nullablePositiveInt(payload.get("lineCount"));
        StartWorkflowCommand command = new StartWorkflowCommand(
                workflowId,
                betId,
                totalLegs,
                occurredAt,
                initialStake,
                currency,
                accountId,
                channel,
                selectionFormat,
                placeMasks,
                lineCount,
                legPoolIds
        );
        workflowService.startWorkflow(command);
        return command;
    }

    private LegSettledCommand handleLegSettled(Map<String, Object> payload, Instant occurredAt) {
        UUID workflowId = requiredUuid(payload, "workflowId", "workflow_id", "rollBetId", "roll_bet_id");
        UUID betId = requiredUuid(payload, "betId", "bet_id");
        int legNumber = requiredPositiveInt(payload, "legNumber", "leg_number");
        LegSettlementOutcome outcome = settlementOutcome(payload.getOrDefault("outcome", payload.get("status")));
        boolean finalLeg = bool(payload.getOrDefault("finalLeg", payload.get("final_leg")));
        BigDecimal carryForward = decimal(payload.getOrDefault("carryForwardAmount", payload.get("carryForwardStake")));
        BigDecimal finalPayout = decimal(payload.getOrDefault("payoutAmount", payload.get("finalPayoutAmount")));
        String currency = stringOrDefault(payload.get("currency"), "SGD");
        LegSettledCommand command = new LegSettledCommand(
                workflowId,
                betId,
                legNumber,
                outcome,
                finalLeg,
                occurredAt,
                carryForward,
                finalPayout,
                currency
        );
        workflowService.recordLegSettled(command);
        return command;
    }

    private void ensureCompleteLegPoolMappings(Map<Integer, String> legPoolIds, int totalLegs) {
        for (int leg = 1; leg <= totalLegs; leg++) {
            String poolId = legPoolIds.get(leg);
            if (poolId == null || poolId.isBlank()) {
                throw new IllegalArgumentException("Missing poolId for leg " + leg);
            }
        }
    }

    private String requiredString(Map<String, Object> payload, String... keys) {
        for (String key : keys) {
            String value = string(payload.get(key));
            if (value != null) {
                return value;
            }
        }
        throw new IllegalArgumentException("Missing non-blank value for keys " + String.join(", ", keys));
    }

    private UUID requiredUuid(Map<String, Object> payload, String... keys) {
        for (String key : keys) {
            Object value = payload.get(key);
            if (value != null) {
                return uuid(key, value);
            }
        }
        throw new IllegalArgumentException("Missing UUID value for keys " + String.join(", ", keys));
    }

    private UUID uuid(String field, Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof CharSequence text && !text.toString().trim().isEmpty()) {
            return IdentifierCompat.parse(field, text.toString());
        }
        if (value != null) {
            return deterministicUuid(field, value.toString());
        }
        throw new IllegalArgumentException("Missing identifier for " + field);
    }

    private UUID deterministicUuid(String namespace, String seed) {
        String normalized = namespace + ":" + seed;
        return UUID.nameUUIDFromBytes(normalized.getBytes(StandardCharsets.UTF_8));
    }

    private int legCount(Object legsValue, Object totalLegsValue) {
        JsonNode legsNode = asNode(legsValue);
        if (legsNode != null && legsNode.isArray() && legsNode.size() > 0) {
            return legsNode.size();
        }
        if (legsValue instanceof JsonNode node && node.isArray() && node.size() > 0) {
            return node.size();
        }
        if (legsValue instanceof List<?> list && !list.isEmpty()) {
            return list.size();
        }
        if (totalLegsValue instanceof Number number && number.intValue() > 0) {
            return number.intValue();
        }
        if (totalLegsValue instanceof String str && !str.isBlank()) {
            return Math.max(1, Integer.parseInt(str));
        }
        throw new IllegalArgumentException("roll-bet-placed payload must include legs or totalLegs");
    }

    private int requiredPositiveInt(Map<String, Object> payload, String... keys) {
        for (String key : keys) {
            Object value = payload.get(key);
            if (value instanceof Number number && number.intValue() > 0) {
                return number.intValue();
            }
            if (value instanceof String str && !str.isBlank()) {
                int parsed = Integer.parseInt(str);
                if (parsed > 0) {
                    return parsed;
                }
            }
        }
        throw new IllegalArgumentException("Missing positive integer value for keys " + String.join(", ", keys));
    }

    private Integer nullablePositiveInt(Object value) {
        if (value instanceof JsonNode node) {
            if (node.isInt() || node.isLong()) {
                int parsed = node.intValue();
                return parsed > 0 ? parsed : null;
            }
            if (node.isTextual()) {
                String text = node.asText();
                if (!text.isBlank()) {
                    int parsed = Integer.parseInt(text);
                    return parsed > 0 ? parsed : null;
                }
            }
        }
        if (value instanceof Number number && number.intValue() > 0) {
            return number.intValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            int parsed = Integer.parseInt(str);
            return parsed > 0 ? parsed : null;
        }
        return null;
    }

    private Map<Integer, String> legPoolIds(Object legsValue) {
        JsonNode node = asNode(legsValue);
        if (node != null && node.isArray() && node.size() > 0) {
            Map<Integer, String> resolved = new HashMap<>();
            for (JsonNode leg : node) {
                Integer legNumber = nullablePositiveInt(leg.get("legNumber") == null ? leg.get("leg_number") : leg.get("legNumber"));
                String poolId = string(leg.get("poolId") == null ? leg.get("pool_id") : leg.get("poolId"));
                if (legNumber != null && poolId != null) {
                    resolved.put(legNumber, poolId);
                }
            }
            return resolved;
        }
        if (!(legsValue instanceof List<?> list) || list.isEmpty()) {
            return Map.of();
        }
        Map<Integer, String> resolved = new HashMap<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> leg)) {
                continue;
            }
            Object legNumberRaw = leg.get("legNumber");
            if (legNumberRaw == null) {
                legNumberRaw = leg.get("leg_number");
            }
            Object poolIdRaw = leg.get("poolId");
            if (poolIdRaw == null) {
                poolIdRaw = leg.get("pool_id");
            }
            Integer legNumber = nullablePositiveInt(legNumberRaw);
            String poolId = string(poolIdRaw);
            if (legNumber != null && poolId != null) {
                resolved.put(legNumber, poolId);
            }
        }
        return resolved;
    }

    private List<Long> placeMasks(Object value) {
        JsonNode node = asNode(value);
        if (node != null && node.isArray()) {
            java.util.ArrayList<Long> resolved = new java.util.ArrayList<>();
            for (JsonNode mask : node) {
                Long parsed = longValue(mask);
                if (parsed != null) {
                    resolved.add(parsed);
                }
            }
            return List.copyOf(resolved);
        }
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        return list.stream()
                .map(this::longValue)
                .filter(Objects::nonNull)
                .toList();
    }

    private JsonNode asNode(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof JsonNode node) {
            return node;
        }
        return objectMapper.valueToTree(value);
    }

    private Long longValue(Object value) {
        if (value instanceof JsonNode node) {
            if (node.isIntegralNumber()) {
                return node.longValue();
            }
            if (node.isTextual()) {
                String text = node.asText();
                if (!text.isBlank()) {
                    return Long.decode(text.trim());
                }
            }
            return null;
        }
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
                return new BigDecimal(node.asText());
            }
            if (node.isObject()) {
                JsonNode units = node.get("units");
                JsonNode nanos = node.get("nanos");
                if (units != null && units.isNumber()) {
                    BigDecimal amount = BigDecimal.valueOf(units.longValue());
                    if (nanos != null && nanos.isNumber()) {
                        amount = amount.add(BigDecimal.valueOf(nanos.longValue(), 9));
                    }
                    return amount;
                }
            }
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof Map<?, ?> map) {
            Object units = map.get("units");
            Object nanos = map.get("nanos");
            if (units instanceof Number unitNumber) {
                BigDecimal amount = BigDecimal.valueOf(unitNumber.longValue());
                if (nanos instanceof Number nanosNumber) {
                    amount = amount.add(BigDecimal.valueOf(nanosNumber.longValue(), 9));
                }
                return amount;
            }
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal decimal(Object value) {
        if (value instanceof JsonNode node) {
            if (node.isNumber() || node.isTextual()) {
                String text = node.asText();
                if (!text.isBlank()) {
                    return new BigDecimal(text);
                }
            }
            if (node.isObject()) {
                return money(node);
            }
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof String str && !str.isBlank()) {
            return new BigDecimal(str);
        }
        if (value instanceof Map<?, ?> map) {
            return money(map);
        }
        return BigDecimal.ZERO;
    }

    private boolean bool(Object value) {
        if (value instanceof JsonNode node) {
            if (node.isBoolean()) {
                return node.booleanValue();
            }
            if (node.isTextual()) {
                String text = node.asText();
                if (!text.isBlank()) {
                    return Boolean.parseBoolean(text);
                }
            }
            return false;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String str && !str.isBlank()) {
            return Boolean.parseBoolean(str);
        }
        return false;
    }

    private String string(Object value) {
        if (value instanceof JsonNode node) {
            if (node.isTextual() || node.isNumber() || node.isBoolean()) {
                String text = node.asText();
                return text == null || text.isBlank() ? null : text;
            }
            return null;
        }
        if (value instanceof String str && !str.isBlank()) {
            return str;
        }
        if (value != null) {
            String resolved = value.toString().trim();
            if (!resolved.isBlank()) {
                return resolved;
            }
        }
        return null;
    }

    private String stringOrDefault(Object value, String fallback) {
        String resolved = string(value);
        if (resolved == null || resolved.isBlank()) {
            return fallback;
        }
        return resolved;
    }

    private LegSettlementOutcome settlementOutcome(Object value) {
        if (value instanceof LegSettlementOutcome outcome) {
            return outcome;
        }
        if (value instanceof String str && !str.isBlank()) {
            String normalized = str.trim().toUpperCase();
            if ("WON".equals(normalized)) {
                return LegSettlementOutcome.WIN;
            }
            if ("LOST".equals(normalized)) {
                return LegSettlementOutcome.LOSS;
            }
            if ("REFUNDED".equals(normalized)) {
                return LegSettlementOutcome.REFUND;
            }
            return LegSettlementOutcome.valueOf(normalized);
        }
        return LegSettlementOutcome.WIN;
    }

    private String currency(Object value) {
        if (value instanceof Map<?, ?> map) {
            Object currencyCode = map.get("currencyCode");
            if (currencyCode == null) {
                currencyCode = map.get("currency_code");
            }
            if (currencyCode instanceof String code && !code.isBlank()) {
                return code;
            }
        }
        return "SGD";
    }
}
