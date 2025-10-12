package com.zero.common.domain.events.notification;

import java.time.Instant;
import java.util.Map;

/**
 * Event payload for operator/admin alerts.
 */
public record AdminAlertData(String alertId,
                             String severity,
                             String component,
                             String message,
                             String sourceEvent,
                             Instant createdAt,
                             Map<String, String> attributes) {

    public AdminAlertData {
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}
