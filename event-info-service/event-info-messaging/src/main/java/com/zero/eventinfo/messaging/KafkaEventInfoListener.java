package com.zero.eventinfo.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.eventinfo.application.port.in.command.BetSettledProjectionCommand;
import com.zero.eventinfo.application.port.in.command.PoolTotalsProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceCancelledProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceCreatedProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceResultProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceStatusProjectionCommand;
import com.zero.eventinfo.application.port.in.command.WalletCreditProjectionCommand;
import com.zero.eventinfo.application.service.RaceProjectionService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Component
public class KafkaEventInfoListener {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventInfoListener.class);

    private final ObjectMapper objectMapper;
    private final RaceProjectionService raceProjectionService;

    public KafkaEventInfoListener(ObjectMapper objectMapper,
                                  RaceProjectionService raceProjectionService) {
        this.objectMapper = objectMapper;
        this.raceProjectionService = raceProjectionService;
    }

    private static final String TOPIC_EVENT = "zero.event.evt.v1";
    private static final String TOPIC_POOL = "zero.pool.evt.v1";
    private static final String TOPIC_SETTLEMENT = "zero.settlement.evt.v1";
    private static final String TOPIC_WALLET = "zero.wallet.evt.v1";
    private static final String TOPIC_WAGERING = "zero.wagering.evt.v1";

    @KafkaListener(
            topics = {
                    TOPIC_EVENT,
                    TOPIC_POOL,
                    TOPIC_SETTLEMENT,
                    TOPIC_WALLET,
                    TOPIC_WAGERING
            },
            groupId = "event-info-service"
    )
    public void consume(@Payload String message, ConsumerRecord<String, String> record) {
        try {
            EventEnvelope envelope = objectMapper.readValue(message, EventEnvelope.class);
            dispatch(envelope);
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize message on topic {}: {}", record.topic(), e.getMessage(), e);
        } catch (Exception e) {
            log.error("Failed to process message on topic {}: {}", record.topic(), e.getMessage(), e);
        }
    }

    private void dispatch(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        String type = envelope.eventType();
        if (type == null) {
            log.warn("Event without type ignored: {}", envelope);
            return;
        }
        switch (type) {
            case "race.created" -> raceProjectionService.onRaceCreated(mapRaceCreated(envelope));
            case "race.opened" -> raceProjectionService.onRaceOpened(mapRaceStatus(envelope));
            case "race.closed" -> raceProjectionService.onRaceClosed(mapRaceStatus(envelope));
            case "race.result" -> raceProjectionService.onRaceResult(mapRaceResult(envelope));
            case "race.abandoned" -> raceProjectionService.onRaceCancelled(mapRaceCancelled(envelope));
            case "pool.activated" -> raceProjectionService.onPoolTotalsUpdated(mapPoolActivated(envelope));
            case "pool.totals" -> raceProjectionService.onPoolTotalsUpdated(mapPoolTotals(envelope));
            case "bet.settled" -> raceProjectionService.onBetSettled(mapBetSettled(envelope));
            case "betting.bet.registered.v1" -> log.debug("Bet registered event received for projection update: {}", envelope.payload());
            case "betting.bet.rejected.v1" -> log.debug("Bet rejected event received for projection update: {}", envelope.payload());
            case "wallet.credit.completed" -> raceProjectionService.onWalletCredit(mapWalletCredit(envelope));
            default -> log.debug("Ignoring unsupported event type {}", type);
        }
    }

    private RaceCreatedProjectionCommand mapRaceCreated(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        OffsetDateTime scheduled = resolveSchedule(payload.get("scheduledStartTime"), envelope.occurredAt());
        return new RaceCreatedProjectionCommand(
                uuid(payload.get("raceId")),
                uuid(payload.get("meetingId")),
                integer(payload.get("raceNumber")),
                scheduled,
                string(payload.get("meetingName")),
                string(payload.get("venue")),
                envelope.occurredAt()
        );
    }

    private RaceStatusProjectionCommand mapRaceStatus(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        OffsetDateTime scheduled = resolveSchedule(payload.get("scheduledStartTime"), envelope.occurredAt());
        return new RaceStatusProjectionCommand(
                uuid(payload.get("raceId")),
                uuid(payload.get("meetingId")),
                integer(payload.get("raceNumber")),
                scheduled,
                string(payload.get("meetingName")),
                string(payload.get("venue")),
                envelope.occurredAt()
        );
    }

    private RaceResultProjectionCommand mapRaceResult(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        return new RaceResultProjectionCommand(
                uuid(payload.get("raceId")),
                string(payload.get("officialOutcome")),
                envelope.occurredAt()
        );
    }

    private RaceCancelledProjectionCommand mapRaceCancelled(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        return new RaceCancelledProjectionCommand(
                uuid(payload.get("raceId")),
                string(payload.get("reason")),
                envelope.occurredAt()
        );
    }

    private PoolTotalsProjectionCommand mapPoolActivated(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        return new PoolTotalsProjectionCommand(
                uuid(payload.get("raceId")),
                uuid(payload.get("poolId")),
                string(payload.get("poolCode")),
                0L,
                envelope.occurredAt()
        );
    }

    private PoolTotalsProjectionCommand mapPoolTotals(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        return new PoolTotalsProjectionCommand(
                uuid(payload.get("raceId")),
                uuid(payload.get("poolId")),
                string(payload.get("poolCode")),
                longValue(payload.get("totalStakeCents")),
                instant(payload.getOrDefault("updatedAt", envelope.occurredAt()))
        );
    }

    private BetSettledProjectionCommand mapBetSettled(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        return new BetSettledProjectionCommand(
                uuid(payload.get("raceId")),
                longValue(payload.getOrDefault("payoutCents", payload.getOrDefault("payout", 0))),
                envelope.occurredAt()
        );
    }

    private WalletCreditProjectionCommand mapWalletCredit(EventEnvelope envelope) {
        Map<String, Object> payload = envelope.payload();
        Object raceIdValue = payload.get("raceId");
        if (raceIdValue == null) {
            log.debug("wallet.credit.completed without raceId ignored: {}", envelope);
            throw new IllegalArgumentException("wallet.credit.completed missing raceId");
        }
        return new WalletCreditProjectionCommand(
                uuid(raceIdValue),
                longValue(payload.getOrDefault("amountCents", payload.getOrDefault("creditCents", 0))),
                envelope.occurredAt()
        );
    }

    private UUID uuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String str && !str.isBlank()) {
            return UUID.fromString(str);
        }
        throw new IllegalArgumentException("Value %s is not a UUID".formatted(value));
    }

    private int integer(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String str) {
            return Integer.parseInt(str);
        }
        throw new IllegalArgumentException("Value %s is not an integer".formatted(value));
    }

    private long longValue(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            return Long.parseLong(str);
        }
        return 0L;
    }

    private String string(Object value) {
        return value == null ? null : value.toString();
    }

    private OffsetDateTime resolveSchedule(Object value, Instant fallback) {
        if (value instanceof OffsetDateTime odt) {
            return odt;
        }
        if (value instanceof String str && !str.isBlank()) {
            return OffsetDateTime.parse(str);
        }
        if (fallback != null) {
            return OffsetDateTime.ofInstant(fallback, java.time.ZoneOffset.UTC);
        }
        return OffsetDateTime.now();
    }

    private Instant instant(Object value) {
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof String str && !str.isBlank()) {
            return Instant.parse(str);
        }
        return Instant.now();
    }
}
