package com.zero.common.domain.events.notification;

import java.time.Instant;
import java.util.Map;

/**
 * Event payload for end-user notifications.
 */
public record UserAlertData(String alertId,
                            String userId,
                            String channel,
                            String target,
                            String message,
                            String sourceEvent,
                            Instant createdAt,
                            Map<String, String> attributes) {

    public UserAlertData {
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }
}
