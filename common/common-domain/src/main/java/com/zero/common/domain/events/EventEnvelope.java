package com.zero.common.domain.events;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Canonical event envelope shared across every Kafka topic.
 */
public final class EventEnvelope<T> {

    private final String eventId;
    private final String eventType;
    private final String eventVersion;
    private final Instant occurredAt;
    private final Instant producedAt;
    private final String correlationId;
    private final String causationId;
    private final String tenantId;
    private final String partitionKey;
    private final String schemaRef;
    private final String schemaVersion;
    private final String source;
    private final T payload;
    private final Map<String, String> metadata;

    public EventEnvelope(String eventId,
                         String eventType,
                         String eventVersion,
                         Instant timestamp,
                         String correlationId,
                         String source,
                         T payload) {
        this(builder(eventId, eventType, eventVersion, timestamp, source, payload)
                .correlationId(correlationId)
                .producedAt(timestamp)
                .partitionKey(correlationId));
    }

    private EventEnvelope(Builder<T> builder) {
        this.eventId = builder.eventId;
        this.eventType = builder.eventType;
        this.eventVersion = builder.eventVersion;
        this.occurredAt = builder.occurredAt;
        this.producedAt = builder.producedAt != null ? builder.producedAt : builder.occurredAt;
        this.correlationId = Objects.requireNonNull(builder.correlationId, "correlationId must be provided");
        this.causationId = builder.causationId;
        this.tenantId = builder.tenantId;
        this.partitionKey = builder.partitionKey;
        this.schemaRef = builder.schemaRef;
        this.schemaVersion = builder.schemaVersion;
        this.source = builder.source;
        this.payload = builder.payload;
        this.metadata = builder.metadata == null || builder.metadata.isEmpty()
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(builder.metadata));
    }

    public static <T> Builder<T> builder(String eventId,
                                         String eventType,
                                         String eventVersion,
                                         Instant occurredAt,
                                         String source,
                                         T payload) {
        return new Builder<>(eventId, eventType, eventVersion, occurredAt, source, payload);
    }

    public String eventId() {
        return eventId;
    }

    public String eventType() {
        return eventType;
    }

    public String eventVersion() {
        return eventVersion;
    }

    public Instant timestamp() {
        return occurredAt;
    }

    public Instant occurredAt() {
        return occurredAt;
    }

    public Instant producedAt() {
        return producedAt;
    }

    public String correlationId() {
        return correlationId;
    }

    public Optional<String> causationId() {
        return Optional.ofNullable(causationId);
    }

    public Optional<String> tenantId() {
        return Optional.ofNullable(tenantId);
    }

    public Optional<String> partitionKey() {
        return Optional.ofNullable(partitionKey);
    }

    public Optional<String> schemaRef() {
        return Optional.ofNullable(schemaRef);
    }

    public Optional<String> schemaVersion() {
        return Optional.ofNullable(schemaVersion);
    }

    public String source() {
        return source;
    }

    public T payload() {
        return payload;
    }

    public Map<String, String> metadata() {
        return metadata;
    }

    public static final class Builder<T> {
        private final String eventId;
        private final String eventType;
        private final String eventVersion;
        private final Instant occurredAt;
        private final String source;
        private final T payload;

        private Instant producedAt;
        private String correlationId;
        private String causationId;
        private String tenantId;
        private String partitionKey;
        private String schemaRef;
        private String schemaVersion;
        private Map<String, String> metadata = Collections.emptyMap();

        private Builder(String eventId,
                        String eventType,
                        String eventVersion,
                        Instant occurredAt,
                        String source,
                        T payload) {
            this.eventId = Objects.requireNonNull(eventId, "eventId");
            this.eventType = Objects.requireNonNull(eventType, "eventType");
            this.eventVersion = Objects.requireNonNull(eventVersion, "eventVersion");
            this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
            this.source = Objects.requireNonNull(source, "source");
            this.payload = Objects.requireNonNull(payload, "payload");
        }

        public Builder<T> correlationId(String correlationId) {
            this.correlationId = Objects.requireNonNull(correlationId, "correlationId");
            return this;
        }

        public Builder<T> causationId(String causationId) {
            this.causationId = causationId;
            return this;
        }

        public Builder<T> tenantId(String tenantId) {
            this.tenantId = tenantId;
            return this;
        }

        public Builder<T> producedAt(Instant producedAt) {
            this.producedAt = Objects.requireNonNull(producedAt, "producedAt");
            return this;
        }

        public Builder<T> partitionKey(String partitionKey) {
            this.partitionKey = partitionKey;
            return this;
        }

        public Builder<T> schemaRef(String schemaRef) {
            this.schemaRef = schemaRef;
            return this;
        }

        public Builder<T> schemaVersion(String schemaVersion) {
            this.schemaVersion = schemaVersion;
            return this;
        }

        public Builder<T> metadata(Map<String, String> metadata) {
            Objects.requireNonNull(metadata, "metadata");
            this.metadata = new LinkedHashMap<>(metadata);
            return this;
        }

        public Builder<T> addMetadata(String key, String value) {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(value, "value");
            if (!(this.metadata instanceof LinkedHashMap)) {
                this.metadata = new LinkedHashMap<>(this.metadata);
            }
            this.metadata.put(key, value);
            return this;
        }

        public EventEnvelope<T> build() {
            Objects.requireNonNull(correlationId, "correlationId must be provided before building envelope");
            return new EventEnvelope<>(this);
        }
    }
}
