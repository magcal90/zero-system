package com.zero.dividend.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventConsumer;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.dividend.domain.application.service.DividendCalculationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class PoolSnapshotConsumer extends KafkaEventConsumer<PoolSnapshotData> {

    private static final Logger LOGGER = LoggerFactory.getLogger(PoolSnapshotConsumer.class);
    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of("PoolSnapshot", "pool.snapshot.v1");
    private static final String SCHEMA_REFERENCE = "events/pool.snapshot.v1.json";

    private final DividendCalculationService calculationService;
    private final ProtobufEnvelopeMapper envelopeMapper;

    public PoolSnapshotConsumer(DividendCalculationService calculationService,
                                ProtobufEnvelopeMapper envelopeMapper,
                                EnvelopeValidator envelopeValidator,
                                PayloadValidator payloadValidator) {
        super(envelopeValidator, payloadValidator);
        this.calculationService = calculationService;
        this.envelopeMapper = envelopeMapper;
    }

    @KafkaListener(topics = KafkaTopics.POOL_EVENTS, groupId = "dividend-pool-snapshots")
    public void onMessage(@Payload byte[] payload) {
        try {
            com.zero.events.common.v1.EventEnvelope proto = com.zero.events.common.v1.EventEnvelope.parseFrom(payload);
            EventEnvelope<PoolSnapshotData> envelope = envelopeMapper.fromProto(proto, PoolSnapshotData.class);
            if (!SUPPORTED_EVENT_TYPES.contains(envelope.eventType())) {
                LOGGER.debug("Ignoring pool event {}", envelope.eventType());
                return;
            }
            consume(envelope, SCHEMA_REFERENCE);
        } catch (Exception ex) {
            LOGGER.error("Failed to deserialize pool snapshot event", ex);
        }
    }

    @Override
    protected void handle(EventEnvelope<PoolSnapshotData> envelope) {
        calculationService.storeSnapshot(envelope.payload());
    }
}
