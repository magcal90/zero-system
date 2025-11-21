package com.zero.common.application.messaging;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.race.RaceResultPublishedData;
import com.zero.common.domain.events.race.RaceRunnerResult;
import com.zero.common.v1.Attribute;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ProtobufEnvelopeMapperTest {

    private final ProtobufEnvelopeMapper mapper = new ProtobufEnvelopeMapper(new ProtobufEventMapper());

    @Test
    void mapsEnvelopeMetadataIntoAttributes() {
        RaceResultPublishedData payload = new RaceResultPublishedData(
                "race-123",
                List.of(new RaceRunnerResult(1, "5", false)),
                List.of(),
                Instant.parse("2025-01-01T00:00:00Z"),
                "rules-v1"
        );
        Instant occurredAt = Instant.parse("2025-01-01T00:00:01Z");
        Instant producedAt = occurredAt.plusSeconds(5);

        EventEnvelope<RaceResultPublishedData> envelope = EventEnvelope.<RaceResultPublishedData>builder(
                        "evt-1",
                        "race.result.published.v1",
                        "v1",
                        occurredAt,
                        "event-service",
                        payload)
                .correlationId("corr-1")
                .producedAt(producedAt)
                .partitionKey("race-123")
                .schemaRef("https://schemas.zero/race.result.published.v1.json")
                .schemaVersion("1")
                .tenantId("ZP")
                .causationId("cause-1")
                .metadata(Map.of("custom", "value"))
                .build();

        var proto = mapper.toProto(envelope);
        Map<String, String> attributes = proto.getMetadata()
                .getAttributesList()
                .stream()
                .collect(Collectors.toMap(Attribute::getKey, Attribute::getValue));

        assertThat(attributes)
                .containsEntry("producedAt", producedAt.toString())
                .containsEntry("partitionKey", "race-123")
                .containsEntry("schemaRef", "https://schemas.zero/race.result.published.v1.json")
                .containsEntry("schemaVersion", "1")
                .containsEntry("tenantId", "ZP")
                .containsEntry("causationId", "cause-1")
                .containsEntry("custom", "value");
    }

    @Test
    void restoresReservedFieldsFromAttributes() {
        RaceResultPublishedData payload = new RaceResultPublishedData(
                "race-234",
                List.of(new RaceRunnerResult(1, "3", false)),
                List.of(),
                Instant.parse("2025-02-01T00:00:00Z"),
                "rules-v2"
        );
        Instant occurredAt = Instant.parse("2025-02-01T00:00:01Z");
        Instant producedAt = occurredAt.plusSeconds(10);

        EventEnvelope<RaceResultPublishedData> envelope = EventEnvelope.<RaceResultPublishedData>builder(
                        "evt-2",
                        "race.result.published.v1",
                        "v1",
                        occurredAt,
                        "event-service",
                        payload)
                .correlationId("corr-2")
                .producedAt(producedAt)
                .partitionKey("race-234")
                .schemaRef("https://schemas.zero/race.result.published.v1.json")
                .schemaVersion("2")
                .tenantId("SGP")
                .causationId("cause-2")
                .metadata(Map.of("custom", "value-2"))
                .build();

        var roundTripped = mapper.fromProto(mapper.toProto(envelope), RaceResultPublishedData.class);

        assertThat(roundTripped.partitionKey()).contains("race-234");
        assertThat(roundTripped.schemaRef()).contains("https://schemas.zero/race.result.published.v1.json");
        assertThat(roundTripped.schemaVersion()).contains("2");
        assertThat(roundTripped.tenantId()).contains("SGP");
        assertThat(roundTripped.causationId()).contains("cause-2");
        assertThat(roundTripped.producedAt()).isEqualTo(producedAt);
        assertThat(roundTripped.metadata()).containsEntry("custom", "value-2");
    }
}
