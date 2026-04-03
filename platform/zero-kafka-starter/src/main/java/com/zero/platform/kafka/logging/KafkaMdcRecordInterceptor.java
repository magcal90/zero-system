package com.zero.platform.kafka.logging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.MDC;
import org.springframework.kafka.listener.RecordInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * Enriches MDC with Kafka record context and common envelope identifiers.
 */
public class KafkaMdcRecordInterceptor implements RecordInterceptor<Object, Object> {

    private static final String TOPIC = "kafkaTopic";
    private static final String PARTITION = "kafkaPartition";
    private static final String OFFSET = "kafkaOffset";
    private static final String EVENT_ID = "eventId";
    private static final String EVENT_TYPE = "eventType";
    private static final String CORRELATION_ID = "correlationId";
    private static final String REQUEST_ID = "requestId";
    private static final String WORKFLOW_ID = "workflowId";

    private final ObjectMapper objectMapper;

    public KafkaMdcRecordInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ConsumerRecord<Object, Object> intercept(ConsumerRecord<Object, Object> record, Consumer<Object, Object> consumer) {
        if (record == null) {
            return null;
        }
        MDC.put(TOPIC, record.topic());
        MDC.put(PARTITION, Integer.toString(record.partition()));
        MDC.put(OFFSET, Long.toString(record.offset()));

        putIfPresent(EVENT_ID, readFromHeaders(record, "eventId"));
        putIfPresent(EVENT_TYPE, readFromHeaders(record, "eventType"));
        putIfPresent(CORRELATION_ID, firstNonBlank(
                readFromHeaders(record, "correlationId"),
                readFromHeaders(record, "x-correlation-id"),
                readFromHeaders(record, "X-Correlation-Id")
        ));
        putIfPresent(REQUEST_ID, firstNonBlank(
                readFromHeaders(record, "requestId"),
                readFromHeaders(record, "x-request-id"),
                readFromHeaders(record, "X-Request-Id")
        ));
        putIfPresent(WORKFLOW_ID, readFromHeaders(record, "workflowId"));

        enrichFromPayload(record.value());
        return record;
    }

    @Override
    public void clearThreadState(Consumer<?, ?> consumer) {
        MDC.remove(TOPIC);
        MDC.remove(PARTITION);
        MDC.remove(OFFSET);
        MDC.remove(EVENT_ID);
        MDC.remove(EVENT_TYPE);
        MDC.remove(CORRELATION_ID);
        MDC.remove(REQUEST_ID);
        MDC.remove(WORKFLOW_ID);
    }

    private void enrichFromPayload(Object value) {
        JsonNode root = toJson(value);
        if (root == null || root.isMissingNode() || root.isNull()) {
            return;
        }
        putIfPresent(EVENT_ID, firstNonBlank(
                text(root, "eventId"),
                text(root.path("metadata"), "eventId")
        ));
        putIfPresent(EVENT_TYPE, firstNonBlank(
                text(root, "eventType"),
                text(root.path("metadata"), "eventType"),
                text(root, "type")
        ));
        putIfPresent(CORRELATION_ID, firstNonBlank(
                text(root, "correlationId"),
                text(root.path("metadata"), "correlationId")
        ));
        putIfPresent(REQUEST_ID, firstNonBlank(
                text(root, "requestId"),
                text(root.path("metadata"), "requestId")
        ));
        putIfPresent(WORKFLOW_ID, firstNonBlank(
                text(root, "workflowId"),
                text(root.path("metadata"), "workflowId")
        ));
    }

    private JsonNode toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            if (value instanceof byte[] bytes) {
                return objectMapper.readTree(bytes);
            }
            if (value instanceof String text) {
                return objectMapper.readTree(text);
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        String text = value.asText();
        return text == null || text.isBlank() ? null : text;
    }

    private static String readFromHeaders(ConsumerRecord<?, ?> record, String headerName) {
        Header header = record.headers().lastHeader(headerName);
        if (header == null || header.value() == null) {
            return null;
        }
        String value = new String(header.value(), StandardCharsets.UTF_8);
        return value.isBlank() ? null : value;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static void putIfPresent(String key, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        MDC.put(key, value);
    }
}
