package com.zero.common.domain.messaging;

/**
 * Shared Kafka header names used across the Zero platform.
 */
public final class EventHeaderNames {

    private EventHeaderNames() {
    }

    public static final String MESSAGE_ID = "message-id";
    public static final String MESSAGE_TYPE = "message-type";
    public static final String MESSAGE_VERSION = "message-version";
    public static final String MESSAGE_GROUP = "message-group";
    public static final String EVENT_TIMESTAMP = "event-timestamp";
    public static final String PRODUCED_AT = "produced-at";
    public static final String CORRELATION_ID = "x-correlation-id";
    public static final String CAUSATION_ID = "x-causation-id";
    public static final String TENANT_ID = "x-tenant-id";
    public static final String PARTITION_KEY = "partition-key";
    public static final String SCHEMA_REF = "schema-ref";
    public static final String SCHEMA_VERSION = "schema-version";
    public static final String IDEMPOTENCY_KEY = "x-idempotency-key";
    public static final String RETRY_COUNT = "x-retry-count";
    public static final String TRACE_PARENT = "traceparent";
    public static final String TRACE_STATE = "tracestate";
}
