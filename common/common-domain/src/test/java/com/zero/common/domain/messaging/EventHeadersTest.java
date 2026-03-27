package com.zero.common.domain.messaging;

import com.zero.common.domain.events.EventEnvelope;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EventHeadersTest {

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

        assertEquals("evt-1", headers.get(EventHeaderNames.MESSAGE_ID));
        assertEquals("pool.totals.updated.v1", headers.get(EventHeaderNames.MESSAGE_TYPE));
        assertEquals("v1", headers.get(EventHeaderNames.MESSAGE_VERSION));
        assertEquals("pool-service", headers.get(EventHeaderNames.MESSAGE_GROUP));
        assertEquals("corr-1", headers.get(EventHeaderNames.CORRELATION_ID));
        assertEquals("cause-1", headers.get(EventHeaderNames.CAUSATION_ID));
        assertEquals("pool-1", headers.get(EventHeaderNames.PARTITION_KEY));
        assertEquals("https://schemas.zero-project.io/pool.totals.updated.v1.json", headers.get(EventHeaderNames.SCHEMA_REF));
        assertEquals("1", headers.get(EventHeaderNames.SCHEMA_VERSION));
        assertEquals("custom-value", headers.get("custom-header"));
        assertTrue(headers.containsKey(EventHeaderNames.EVENT_TIMESTAMP));
        assertTrue(headers.containsKey(EventHeaderNames.PRODUCED_AT));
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

        assertEquals("00-abc-123-01", traced.get(EventHeaderNames.TRACE_PARENT));
        assertEquals("vendor=foo", traced.get(EventHeaderNames.TRACE_STATE));
        assertEquals(headers.size() + 2, traced.size());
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

        assertFalse(headers.containsKey(EventHeaderNames.SCHEMA_REF));
        assertFalse(headers.containsKey(EventHeaderNames.SCHEMA_VERSION));
    }
}
