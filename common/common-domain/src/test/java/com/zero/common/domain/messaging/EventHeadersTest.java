package com.zero.common.domain.messaging;

import com.zero.common.domain.events.EventEnvelope;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EventHeadersTest {

    @Test
    void buildsHeaderMapFromEnvelope() {
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        "evt-1",
                        "pool.totals.updated.v1",
                        "v1",
                        Instant.parse("2025-01-01T00:00:00Z"),
                        "pool-service",
                        "{}")
                .correlationId("corr-1")
                .causationId("cause-1")
                .tenantId("ZP")
                .partitionKey("pool-1")
                .schemaRef("https://schemas.zero-project.io/pool.totals.updated.v1.json")
                .schemaVersion("1")
                .metadata(Map.of("custom-header", "custom-value"))
                .build();

        Map<String, String> headers = EventHeaders.fromEnvelope(envelope);

        assertThat(headers.get(EventHeaderNames.MESSAGE_ID)).isEqualTo("evt-1");
        assertThat(headers.get(EventHeaderNames.MESSAGE_TYPE)).isEqualTo("pool.totals.updated.v1");
        assertThat(headers.get(EventHeaderNames.MESSAGE_VERSION)).isEqualTo("v1");
        assertThat(headers.get(EventHeaderNames.MESSAGE_GROUP)).isEqualTo("pool-service");
        assertThat(headers.get(EventHeaderNames.CORRELATION_ID)).isEqualTo("corr-1");
        assertThat(headers.get(EventHeaderNames.CAUSATION_ID)).isEqualTo("cause-1");
        assertThat(headers.get(EventHeaderNames.PARTITION_KEY)).isEqualTo("pool-1");
        assertThat(headers.get(EventHeaderNames.SCHEMA_REF)).isEqualTo("https://schemas.zero-project.io/pool.totals.updated.v1.json");
        assertThat(headers.get(EventHeaderNames.SCHEMA_VERSION)).isEqualTo("1");
        assertThat(headers.get("custom-header")).isEqualTo("custom-value");
        assertThat(headers.containsKey(EventHeaderNames.EVENT_TIMESTAMP)).isTrue();
        assertThat(headers.containsKey(EventHeaderNames.PRODUCED_AT)).isTrue();
    }

    @Test
    void appendsTraceContext() {
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        "evt-2",
                        "wallet.debit.requested.v1",
                        "v1",
                        Instant.parse("2025-03-04T01:02:03Z"),
                        "wagering-service",
                        "{}")
                .correlationId("corr-2")
                .build();

        Map<String, String> headers = EventHeaders.fromEnvelope(envelope);
        Map<String, String> traced = EventHeaders.withTraceparent(headers, "00-abc-123-01", "vendor=foo");

        assertThat(traced.get(EventHeaderNames.TRACE_PARENT)).isEqualTo("00-abc-123-01");
        assertThat(traced.get(EventHeaderNames.TRACE_STATE)).isEqualTo("vendor=foo");
        assertThat(traced.size()).isEqualTo(headers.size() + 2);
    }

    @Test
    void skipsBlankLegacySchemaHeaders() {
        EventEnvelope<String> envelope = EventEnvelope.<String>builder(
                        "evt-3",
                        "event.race.opened.v1",
                        "v1",
                        Instant.parse("2025-03-04T01:02:03Z"),
                        "event-service",
                        "{}")
                .correlationId("corr-3")
                .schemaRef(" ")
                .schemaVersion(" ")
                .build();

        Map<String, String> headers = EventHeaders.fromEnvelope(envelope);

        assertThat(headers.containsKey(EventHeaderNames.SCHEMA_REF)).isFalse();
        assertThat(headers.containsKey(EventHeaderNames.SCHEMA_VERSION)).isFalse();
    }
}
