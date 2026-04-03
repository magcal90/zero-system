package com.zero.notification.messaging;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Lightweight DTO exposing notification channel endpoints to messaging components without
 * leaking the application module's configuration classes.
 */
@Component
class NotificationChannelSettings {

    private final String emailRecipient;
    private final String smsRecipient;
    private final String webhookEndpoint;

    NotificationChannelSettings(@Value("${notification.channels.email.default-recipient:}") String emailRecipient,
                                 @Value("${notification.channels.sms.default-recipient:}") String smsRecipient,
                                 @Value("${notification.channels.webhook.endpoint:}") String webhookEndpoint) {
        this.emailRecipient = emailRecipient;
        this.smsRecipient = smsRecipient;
        this.webhookEndpoint = webhookEndpoint;
    }

    String emailRecipient() {
        return emailRecipient;
    }

    String smsRecipient() {
        return smsRecipient;
    }

    String webhookEndpoint() {
        return webhookEndpoint;
    }
}
