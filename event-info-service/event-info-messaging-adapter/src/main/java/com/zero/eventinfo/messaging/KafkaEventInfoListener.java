package com.zero.eventinfo.messaging;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.identity.IdentifierCompat;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.common.domain.events.pool.PoolActivatedData;
import com.zero.common.domain.events.race.RaceClosedData;
import com.zero.common.domain.events.race.RaceOpenedData;
import com.zero.common.domain.events.race.RaceResultCorrectedData;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.common.domain.events.settlement.SettlementCompletedData;
import com.zero.eventinfo.application.port.in.command.BetRegisteredProjectionCommand;
import com.zero.eventinfo.application.port.in.command.DividendDeclaredProjectionCommand;
import com.zero.eventinfo.application.port.in.command.PoolTotalsProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceResultProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceStatusProjectionCommand;
import com.zero.eventinfo.application.port.in.command.SettlementCompletedProjectionCommand;
import com.zero.eventinfo.application.service.RaceProjectionService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Component
public class KafkaEventInfoListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventInfoListener.class);
    private static final String EVENT_TYPE_RACE_OPENED = "race.opened.v1";
    private static final String EVENT_TYPE_RACE_CLOSED = "race.closed.v1";
    private static final String EVENT_TYPE_RACE_RESULT = "race.result.v1";
    private static final String EVENT_TYPE_RACE_RESULT_PUBLISHED = "race.result.published.v1";
    private static final String EVENT_TYPE_RACE_RESULT_CORRECTED = "race.result.corrected.v1";
    private static final String EVENT_TYPE_BET_PLACED = "betting.bet.placed.v1";
    private static final String EVENT_TYPE_BET_REGISTERED = "betting.bet.registered.v1";
    private static final String EVENT_TYPE_DIVIDEND_DECLARED = "betting.dividend.declared.v1";
    private static final String EVENT_TYPE_SETTLEMENT_COMPLETED = "betting.settlement.completed.v1";
    private static final String EVENT_TYPE_POOL_ACTIVATED = "pool.activated.v1";
    private static final String EVENT_TYPE_ROLL_BET_COMPLETED = "roll-bet.completed.v1";
    private static final String EVENT_TYPE_ROLL_BET_COMPLETED_LEGACY = "roll-bet-completed";

    private final ObjectMapper objectMapper;
    private final RaceProjectionService raceProjectionService;
    private final EnvelopeValidator envelopeValidator;
    private final PayloadValidator payloadValidator;

    public KafkaEventInfoListener(ObjectMapper objectMapper,
                                  RaceProjectionService raceProjectionService,
                                  EnvelopeValidator envelopeValidator,
                                  PayloadValidator payloadValidator) {
        this.objectMapper = objectMapper;
        this.raceProjectionService = raceProjectionService;
        this.envelopeValidator = envelopeValidator;
        this.payloadValidator = payloadValidator;
    }

    @KafkaListener(
            topics = {
                    KafkaTopics.EVENT_EVENTS,
                    KafkaTopics.POOL_EVENTS,
                    KafkaTopics.SETTLEMENT_EVENTS,
                    KafkaTopics.WAGERING_EVENTS,
                    KafkaTopics.DIVIDEND_EVENTS,
                    KafkaTopics.ORCHESTRATOR_EVENTS
            },
            groupId = "event-info-service"
    )
    public void consume(@Payload String message, ConsumerRecord<String, String> record) {
        try {
            EventEnvelope<?> envelope = readEnvelope(message);
            envelopeValidator.validate(envelope);
            dispatch(envelope);
        } catch (JacksonException e) {
            log.error("Failed to deserialize message on topic {}: {}", record.topic(), e.getMessage(), e);
        } catch (Exception e) {
            log.error("Failed to process message on topic {}: {}", record.topic(), e.getMessage(), e);
        }
    }

    private EventEnvelope<?> readEnvelope(String message) throws JacksonException {
        JsonNode root = objectMapper.readTree(message);
        JsonNode envelopeNode = resolveEnvelopeNode(root);
        return objectMapper.treeToValue(envelopeNode, EventEnvelope.class);
    }

    private JsonNode resolveEnvelopeNode(JsonNode root) throws JacksonException {
        if (isEnvelopeNode(root)) {
            return root;
        }
        JsonNode payloadNode = root == null ? null : root.get("payload");
        if (isEnvelopeNode(payloadNode)) {
            return payloadNode;
        }
        throw new JacksonException("Unsupported event record shape: expected envelope or Debezium payload wrapper") { };
    }

    private boolean isEnvelopeNode(JsonNode node) {
        return node != null
                && node.isObject()
                && node.hasNonNull("eventId")
                && node.hasNonNull("eventType")
                && node.has("payload");
    }

    private void dispatch(EventEnvelope<?> envelope) {
        String type = envelope.eventType();
        if (type == null) {
            log.warn("Event without type ignored: {}", envelope);
            return;
        }
        switch (type) {
            case EVENT_TYPE_RACE_OPENED -> handleRaceOpened(envelope);
            case EVENT_TYPE_RACE_CLOSED -> handleRaceClosed(envelope);
            case EVENT_TYPE_RACE_RESULT, EVENT_TYPE_RACE_RESULT_PUBLISHED ->
                    raceProjectionService.onRaceResult(mapRaceResult(envelope));
            case EVENT_TYPE_RACE_RESULT_CORRECTED ->
                    raceProjectionService.onRaceResult(mapRaceResultCorrected(envelope));
            case EVENT_TYPE_BET_REGISTERED -> raceProjectionService.onBetRegistered(mapBetRegistered(envelope));
            case EVENT_TYPE_DIVIDEND_DECLARED -> raceProjectionService.onDividendDeclared(mapDividendDeclared(envelope));
            case EVENT_TYPE_SETTLEMENT_COMPLETED ->
                    raceProjectionService.onSettlementCompleted(mapSettlementCompleted(envelope));
            case EVENT_TYPE_POOL_ACTIVATED -> raceProjectionService.onPoolTotalsUpdated(mapPoolActivated(envelope));
            case EVENT_TYPE_BET_PLACED -> onBetPlacedNoop(envelope);
            case EVENT_TYPE_ROLL_BET_COMPLETED, EVENT_TYPE_ROLL_BET_COMPLETED_LEGACY ->
                    log.debug("Roll bet completion ignored for race projection model");
            default -> log.debug("Ignoring unsupported event type {}", type);
        }
    }

    private void handleRaceOpened(EventEnvelope<?> envelope) {
        RaceOpenedData payload = payload(envelope, RaceOpenedData.class);
        raceProjectionService.onRaceOpened(toRaceOpenedCommand(payload, envelope.occurredAt()));
        for (String poolId : payload.poolIds()) {
            UUID parsedPoolId = IdentifierCompat.parse("poolId", poolId);
            raceProjectionService.onPoolTotalsUpdated(new PoolTotalsProjectionCommand(
                    IdentifierCompat.parse("raceId", payload.raceId()),
                    parsedPoolId,
                    defaultPoolCode(parsedPoolId),
                    0L,
                    envelope.occurredAt()
            ));
        }
    }

    private RaceStatusProjectionCommand mapRaceOpened(EventEnvelope<?> envelope) {
        RaceOpenedData payload = payload(envelope, RaceOpenedData.class);
        return toRaceOpenedCommand(payload, envelope.occurredAt());
    }

    private RaceStatusProjectionCommand toRaceOpenedCommand(RaceOpenedData payload, Instant occurredAt) {
        OffsetDateTime scheduled = payload.scheduledStart() == null
                ? OffsetDateTime.ofInstant(occurredAt, ZoneOffset.UTC)
                : OffsetDateTime.ofInstant(payload.scheduledStart(), ZoneOffset.UTC);
        return new RaceStatusProjectionCommand(
                IdentifierCompat.parse("raceId", payload.raceId()),
                IdentifierCompat.parse("meetingId", payload.meetingId()),
                payload.raceNumber() == null ? 1 : payload.raceNumber(),
                scheduled,
                null,
                null,
                occurredAt
        );
    }

    private RaceResultProjectionCommand mapRaceResult(EventEnvelope<?> envelope) {
        RaceResultPublishedData payload = payload(envelope, RaceResultPublishedData.class);
        return new RaceResultProjectionCommand(
                IdentifierCompat.parse("raceId", payload.raceId()),
                toOfficialOutcome(payload.placings()),
                payload.publishedAt() == null ? envelope.occurredAt() : payload.publishedAt()
        );
    }

    private void handleRaceClosed(EventEnvelope<?> envelope) {
        RaceClosedData payload = payload(envelope, RaceClosedData.class);
        raceProjectionService.onRaceClosed(
                IdentifierCompat.parse("raceId", payload.raceId()),
                payload.closedAt() == null ? envelope.occurredAt() : payload.closedAt()
        );
    }

    private RaceResultProjectionCommand mapRaceResultCorrected(EventEnvelope<?> envelope) {
        RaceResultCorrectedData payload = payload(envelope, RaceResultCorrectedData.class);
        return new RaceResultProjectionCommand(
                IdentifierCompat.parse("raceId", payload.raceId()),
                toOfficialOutcome(payload.placings()),
                payload.correctedAt() == null ? envelope.occurredAt() : payload.correctedAt()
        );
    }

    private BetRegisteredProjectionCommand mapBetRegistered(EventEnvelope<?> envelope) {
        BetRegisteredData payload = payload(envelope, BetRegisteredData.class);
        if (!hasCanonicalSelection(payload)) {
            throw new IllegalArgumentException(
                    "BetRegisteredData missing canonical selection identity: betId=%s eventId=%s"
                            .formatted(payload.betId(), envelope.eventId())
            );
        }
        return new BetRegisteredProjectionCommand(
                IdentifierCompat.parse("poolId", payload.poolId()),
                toMinorUnits(payload.poolTotal()),
                selectionKey(payload),
                payload.selectionMask1(),
                payload.selectionMask2(),
                payload.selectionMask3(),
                payload.selectionMask4(),
                toMinorUnits(payload.selectionTotal()),
                payload.registeredAt() == null ? envelope.occurredAt() : payload.registeredAt()
        );
    }

    private boolean hasCanonicalSelection(BetRegisteredData payload) {
        if (payload == null) {
            return false;
        }
        if (payload.selectionKey() != null && !payload.selectionKey().isBlank()) {
            return true;
        }
        return payload.selectionMask1() != 0L
                || payload.selectionMask2() != 0L
                || payload.selectionMask3() != 0L
                || payload.selectionMask4() != 0L;
    }

    private String selectionKey(BetRegisteredData payload) {
        if (payload.selectionKey() != null && !payload.selectionKey().isBlank()) {
            return payload.selectionKey();
        }
        return null;
    }

    private DividendDeclaredProjectionCommand mapDividendDeclared(EventEnvelope<?> envelope) {
        DividendDeclaredData payload = payload(envelope, DividendDeclaredData.class);
        long declaredDividendCents = java.util.stream.Stream.concat(
                        payload.dividends().values().stream(),
                        payload.selectionDividends().stream().map(DividendDeclaredData.SelectionDividend::dividend)
                )
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .map(this::toMinorUnits)
                .orElse(0L);
        return new DividendDeclaredProjectionCommand(
                IdentifierCompat.parse("raceId", payload.raceId()),
                IdentifierCompat.parse("poolId", payload.poolId()),
                declaredDividendCents,
                payload.declaredAt() == null ? envelope.occurredAt() : payload.declaredAt()
        );
    }

    private SettlementCompletedProjectionCommand mapSettlementCompleted(EventEnvelope<?> envelope) {
        SettlementCompletedData payload = payload(envelope, SettlementCompletedData.class);
        return new SettlementCompletedProjectionCommand(
                IdentifierCompat.parse("poolId", payload.poolId()),
                toMinorUnits(payload.totalPayout()),
                payload.completedAt() == null ? envelope.occurredAt() : payload.completedAt()
        );
    }

    private PoolTotalsProjectionCommand mapPoolActivated(EventEnvelope<?> envelope) {
        PoolActivatedData payload = payload(envelope, PoolActivatedData.class);
        Instant activatedAt = payload.activatedAt() == null ? envelope.occurredAt() : payload.activatedAt();
        return new PoolTotalsProjectionCommand(
                IdentifierCompat.parse("raceId", payload.raceId()),
                IdentifierCompat.parse("poolId", payload.poolId()),
                payload.poolCode(),
                0L,
                activatedAt
        );
    }

    private void onBetPlacedNoop(EventEnvelope<?> envelope) {
        payload(envelope, BetPlacedData.class);
        log.debug("Bet placed consumed as no-op for race projection model");
    }

    private <T> T payload(EventEnvelope<?> envelope, Class<T> targetType) {
        T converted = objectMapper.convertValue(envelope.payload(), targetType);
        payloadValidator.validate(converted);
        return converted;
    }

    private String toOfficialOutcome(List<RaceRunnerResult> placings) {
        if (placings == null || placings.isEmpty()) {
            return "RESULT_DECLARED";
        }
        return placings.stream()
                .sorted(Comparator.comparingInt(RaceRunnerResult::position))
                .map(RaceRunnerResult::runnerNumber)
                .reduce((left, right) -> left + "-" + right)
                .orElse("RESULT_DECLARED");
    }

    private long toMinorUnits(BigDecimal amount) {
        if (amount == null) {
            return 0L;
        }
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValue();
    }

    private String defaultPoolCode(UUID poolId) {
        String raw = poolId.toString().replace("-", "");
        return raw.substring(0, Math.min(8, raw.length())).toUpperCase(Locale.ROOT);
    }

}
