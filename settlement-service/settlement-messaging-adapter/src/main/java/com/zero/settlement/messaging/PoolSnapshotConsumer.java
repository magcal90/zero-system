package com.zero.settlement.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.settlement.domain.application.service.ResultingCoordinationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
class PoolSnapshotConsumer extends KafkaEventConsumer<PoolSnapshotData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(PoolSnapshotConsumer.class);
    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "PoolSnapshot",
            "pool.snapshot.v1"
    );

    private final ResultingCoordinationService coordinationService;
    private final JsonEventEnvelopeReader jsonEnvelopeReader;

    PoolSnapshotConsumer(ResultingCoordinationService coordinationService,
                         JsonEventEnvelopeReader jsonEnvelopeReader,
                         EnvelopeValidator envelopeValidator,
                         PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.coordinationService = coordinationService;
        this.jsonEnvelopeReader = jsonEnvelopeReader;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "settlement-resulting-pool-snapshots")
    public void onMessage(@Payload String payload) {
        try {
            byte[] jsonBytes = payload.getBytes(StandardCharsets.UTF_8);
            String eventType = jsonEnvelopeReader.eventType(jsonBytes);
            if (!SUPPORTED_EVENT_TYPES.contains(eventType)) {
                LOGGER.debug("Ignoring pool event {}", eventType);
                return;
            }
            EventEnvelope<PoolSnapshotData> envelope = jsonEnvelopeReader.fromJson(jsonBytes, PoolSnapshotData.class);
            consume(envelope);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize pool snapshot event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<PoolSnapshotData> envelope) {
        coordinationService.storeSnapshot(envelope.payload());
    }
}
