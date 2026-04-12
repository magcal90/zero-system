package com.zero.orchestrator.messaging;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JavaType;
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
import java.util.Locale;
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
    private static final String FIELD_SCHEMA = "schema";
    private static final String FIELD_PAYLOAD = "payload";
    private static final String FIELD_EVENT_TYPE = "eventType";
    private static final String FIELD_LEG_NUMBER = "legNumber";
    private static final String FIELD_LEG_NUMBER_SNAKE = "leg_number";
    private static final String FIELD_POOL_ID = "poolId";
    private static final String FIELD_POOL_ID_SNAKE = "pool_id";
    private static final String FIELD_UNITS = "units";
    private static final String FIELD_NANOS = "nanos";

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
    public void consumeWagering(@Payload String message, ConsumerRecord<String, String> consumerRecord) {
        consume(message, consumerRecord, SOURCE_TOPIC_WAGERING);
    }

    @KafkaListener(topics = SOURCE_TOPIC_SETTLEMENT, groupId = "orchestrator-service")
    public void consumeSettlement(@Payload String message, ConsumerRecord<String, String> consumerRecord) {
        consume(message, consumerRecord, SOURCE_TOPIC_SETTLEMENT);
    }

    private void consume(String message, ConsumerRecord<String, String> consumerRecord, String expectedTopic) {
        String eventType = "unknown";
        String correlationId = "unknown";
        try {
            EventEnvelope<Map<String, Object>> envelope = readEnvelope(message);
            validateEnvelope(envelope, consumerRecord.topic(), expectedTopic);
            eventType = envelope.eventType();
            correlationId = envelope.correlationId();
            if (supportsRollBetPlaced(envelope.eventType())) {
                if (EVENT_TYPE_ROLL_BET_PLACED_LEGACY.equals(envelope.eventType())) {
                    logLegacyEventType(EVENT_TYPE_ROLL_BET_PLACED_LEGACY, EVENT_TYPE_ROLL_BET_PLACED);
                }
                StartWorkflowCommand command = handleRollBetPlaced(envelope.payload(), envelope.occurredAt());
                metricsRecorder.recordInboundEvent(consumerRecord.topic(), envelope.eventType(), "processed");
                log.info("Workflow event processed topic={} eventType={} correlationId={} workflowId={} betId={} legs={}",
                        consumerRecord.topic(), envelope.eventType(), envelope.correlationId(), command.workflowId(),
                        command.betId(), command.totalLegs());
                return;
            }
            if (supportsLegSettled(envelope.eventType())) {
                if (EVENT_TYPE_LEG_SETTLED_LEGACY.equals(envelope.eventType())) {
                    logLegacyEventType(EVENT_TYPE_LEG_SETTLED_LEGACY, EVENT_TYPE_LEG_SETTLED);
                }
                LegSettledCommand command = handleLegSettled(envelope.payload(), envelope.occurredAt());
                metricsRecorder.recordInboundEvent(consumerRecord.topic(), envelope.eventType(), "processed");
                log.info("Workflow event processed topic={} eventType={} correlationId={} workflowId={} betId={} legNumber={} finalLeg={}",
                        consumerRecord.topic(), envelope.eventType(), envelope.correlationId(), command.workflowId(),
                        command.betId(), command.legNumber(), command.finalLeg());
                return;
            }
            metricsRecorder.recordInboundEvent(consumerRecord.topic(), envelope.eventType(), "ignored");
            log.debug("Ignoring event type {} on topic {}", envelope.eventType(), consumerRecord.topic());
        } catch (JacksonException e) {
            deadLetterPublisher.publish(message, consumerRecord, "DESERIALIZATION_ERROR", e);
            metricsRecorder.recordInboundEvent(consumerRecord.topic(), eventType, "deserialization_error");
            metricsRecorder.recordDeadLetter(consumerRecord.topic(), "DESERIALIZATION_ERROR");
            log.error("Failed to deserialize orchestrator event from {}: {}", consumerRecord.topic(), e.getMessage(), e);
        } catch (IllegalArgumentException e) {
            deadLetterPublisher.publish(message, consumerRecord, "VALIDATION_ERROR", e);
            metricsRecorder.recordInboundEvent(consumerRecord.topic(), eventType, "validation_error");
            metricsRecorder.recordDeadLetter(consumerRecord.topic(), "VALIDATION_ERROR");
            log.error("Rejected orchestrator event from {} eventType={} correlationId={}: {}",
                    consumerRecord.topic(), eventType, correlationId, e.getMessage(), e);
        } catch (Exception e) {
            deadLetterPublisher.publish(message, consumerRecord, "PROCESSING_ERROR", e);
            metricsRecorder.recordInboundEvent(consumerRecord.topic(), eventType, "processing_error");
            metricsRecorder.recordDeadLetter(consumerRecord.topic(), "PROCESSING_ERROR");
            log.error("Failed to process orchestrator event topic={} eventType={} correlationId={}: {}",
                    consumerRecord.topic(), eventType, correlationId, e.getMessage(), e);
        }
    }

    private EventEnvelope<Map<String, Object>> readEnvelope(String message) throws JacksonException {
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
        if (root.has(FIELD_SCHEMA) && root.has(FIELD_PAYLOAD) && root.get(FIELD_PAYLOAD).isObject()) {
            candidate = root.get(FIELD_PAYLOAD);
        }
        if (!candidate.has(FIELD_EVENT_TYPE)
                && candidate.has(FIELD_PAYLOAD)
                && candidate.get(FIELD_PAYLOAD).isObject()
                && candidate.get(FIELD_PAYLOAD).has(FIELD_EVENT_TYPE)) {
            candidate = candidate.get(FIELD_PAYLOAD);
        }
        return candidate;
    }

    private void validateEnvelope(EventEnvelope<Map<String, Object>> envelope, String topic, String expectedTopic) {
        requireNonBlank(envelope.eventId(), "eventId");
        requireNonBlank(envelope.eventType(), FIELD_EVENT_TYPE);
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

    private void logLegacyEventType(String legacyEventType, String canonicalEventType) {
        log.warn("Received legacy eventType {}. Canonical is {}", legacyEventType, canonicalEventType);
    }

    private StartWorkflowCommand handleRollBetPlaced(Map<String, Object> payload, Instant occurredAt) {
        UUID workflowId = requiredUuid(payload, "rollBetId", "roll_bet_id");
        UUID betId = requiredUuid(payload, "betId", "bet_id");
        int totalLegs = legCount(payload.get("legs"), payload.get("totalLegs"));
        String accountId = requiredAccountId(payload);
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
        int legNumber = requiredLegNumber(payload);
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

    private String requiredAccountId(Map<String, Object> payload) {
        String value = string(payload.get("accountId"));
        if (value == null) {
            value = string(payload.get("account_id"));
        }
        if (value != null) {
            return value;
        }
        throw new IllegalArgumentException("Missing non-blank value for keys accountId, account_id");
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
        if (legsNode != null && legsNode.isArray() && !legsNode.isEmpty()) {
            return legsNode.size();
        }
        if (legsValue instanceof JsonNode node && node.isArray() && !node.isEmpty()) {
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

    private int requiredLegNumber(Map<String, Object> payload) {
        Integer parsed = nullablePositiveInt(preferMapField(payload, FIELD_LEG_NUMBER, FIELD_LEG_NUMBER_SNAKE));
        if (parsed != null) {
            return parsed;
        }
        throw new IllegalArgumentException("Missing positive integer value for keys "
                + FIELD_LEG_NUMBER + ", " + FIELD_LEG_NUMBER_SNAKE);
    }

    private Integer nullablePositiveInt(Object value) {
        if (value instanceof JsonNode node) {
            return nullablePositiveIntFromJsonNode(node);
        }
        if (value instanceof Number number && number.intValue() > 0) {
            return number.intValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            return toPositiveIntOrNull(Integer.parseInt(str));
        }
        return null;
    }

    private Map<Integer, String> legPoolIds(Object legsValue) {
        JsonNode node = asNode(legsValue);
        if (node != null && node.isArray() && !node.isEmpty()) {
            return legPoolIdsFromNodeArray(node);
        }
        if (!(legsValue instanceof List<?> list) || list.isEmpty()) {
            return Map.of();
        }
        return legPoolIdsFromList(list);
    }

    private Map<Integer, String> legPoolIdsFromNodeArray(JsonNode nodeArray) {
        Map<Integer, String> resolved = new HashMap<>();
        for (JsonNode leg : nodeArray) {
            Integer legNumber = nullablePositiveInt(preferNodeField(leg, FIELD_LEG_NUMBER, FIELD_LEG_NUMBER_SNAKE));
            String poolId = string(preferNodeField(leg, FIELD_POOL_ID, FIELD_POOL_ID_SNAKE));
            if (legNumber != null && poolId != null) {
                resolved.put(legNumber, poolId);
            }
        }
        return resolved;
    }

    private Map<Integer, String> legPoolIdsFromList(List<?> list) {
        Map<Integer, String> resolved = new HashMap<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> leg)) {
                continue;
            }
            Integer legNumber = nullablePositiveInt(preferMapField(leg, FIELD_LEG_NUMBER, FIELD_LEG_NUMBER_SNAKE));
            String poolId = string(preferMapField(leg, FIELD_POOL_ID, FIELD_POOL_ID_SNAKE));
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
            String text = node.stringValue();
            if (text != null && !text.isBlank()) {
                return Long.decode(text.trim());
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
            return moneyFromJsonNode(node);
        }
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof Map<?, ?> map) {
            return moneyFromMap(map);
        }
        return BigDecimal.ZERO;
    }

    private Integer nullablePositiveIntFromJsonNode(JsonNode node) {
        if (node.isInt() || node.isLong()) {
            return toPositiveIntOrNull(node.intValue());
        }
        String text = node.stringValue();
        if (text == null || text.isBlank()) {
            return null;
        }
        return toPositiveIntOrNull(Integer.parseInt(text));
    }

    private Integer toPositiveIntOrNull(int value) {
        return value > 0 ? value : null;
    }

    private JsonNode preferNodeField(JsonNode node, String primary, String fallback) {
        JsonNode value = node.get(primary);
        return value == null ? node.get(fallback) : value;
    }

    private Object preferMapField(Map<?, ?> map, String primary, String fallback) {
        Object value = map.get(primary);
        return value == null ? map.get(fallback) : value;
    }

    private BigDecimal moneyFromJsonNode(JsonNode node) {
        if (node.isNumber()) {
            return new BigDecimal(node.numberValue().toString());
        }
        if (!node.isObject()) {
            return BigDecimal.ZERO;
        }
        JsonNode units = node.get(FIELD_UNITS);
        if (units == null || !units.isNumber()) {
            return BigDecimal.ZERO;
        }
        JsonNode nanos = node.get(FIELD_NANOS);
        return composeMoney(units.longValue(), nanos);
    }

    private BigDecimal moneyFromMap(Map<?, ?> map) {
        Object units = map.get(FIELD_UNITS);
        if (!(units instanceof Number unitNumber)) {
            return BigDecimal.ZERO;
        }
        return composeMoney(unitNumber.longValue(), map.get(FIELD_NANOS));
    }

    private BigDecimal composeMoney(long units, Object nanosValue) {
        BigDecimal amount = BigDecimal.valueOf(units);
        if (nanosValue instanceof JsonNode nanosNode && nanosNode.isNumber()) {
            return amount.add(BigDecimal.valueOf(nanosNode.longValue(), 9));
        }
        if (nanosValue instanceof Number nanosNumber) {
            return amount.add(BigDecimal.valueOf(nanosNumber.longValue(), 9));
        }
        return amount;
    }

    private BigDecimal decimal(Object value) {
        if (value instanceof JsonNode node) {
            if (node.isNumber()) {
                return new BigDecimal(node.numberValue().toString());
            }
            String text = node.stringValue();
            if (text != null && !text.isBlank()) {
                return new BigDecimal(text);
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
            String text = node.stringValue();
            if (text != null && !text.isBlank()) {
                return Boolean.parseBoolean(text);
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
            String text = scalarText(node);
            return text == null || text.isBlank() ? null : text;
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

    private String scalarText(JsonNode value) {
        if (value == null || value.isMissingNode() || value.isNull()) {
            return null;
        }
        String text = value.stringValue();
        if (text != null) {
            return text;
        }
        if (value.isNumber()) {
            return value.numberValue().toString();
        }
        if (value.isBoolean()) {
            return Boolean.toString(value.booleanValue());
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
            String normalized = str.trim().toUpperCase(Locale.ROOT);
            return switch (normalized) {
                case "WON" -> LegSettlementOutcome.WIN;
                case "LOST" -> LegSettlementOutcome.LOSS;
                case "REFUNDED" -> LegSettlementOutcome.REFUND;
                default -> LegSettlementOutcome.valueOf(normalized);
            };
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
