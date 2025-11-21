package com.zero.notification.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.notification.application.service.dispatch.NotificationDispatcher;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Dispatches notifications to the downstream channel connectors (email, SMS, webhook).
 * Uses lightweight HTTP POSTs to the configured endpoints so the messaging module exercises
 * the same transports the service exposes elsewhere.
 */
@Component
class MessagingNotificationDispatcher implements NotificationDispatcher {

    private static final Logger LOGGER = LoggerFactory.getLogger(MessagingNotificationDispatcher.class);

    private final NotificationChannelSettings channelSettings;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String emailEndpoint;
    private final String emailFrom;
    private final String smsEndpoint;
    private final String webhookEndpoint;

    MessagingNotificationDispatcher(NotificationChannelSettings channelSettings,
                                    ObjectMapper objectMapper,
                                    @Value("${notification.channels.email.endpoint:}") String emailEndpoint,
                                    @Value("${notification.channels.email.from:}") String emailFrom,
                                    @Value("${notification.channels.sms.endpoint:}") String smsEndpoint,
                                    @Value("${notification.channels.webhook.endpoint:}") String webhookEndpoint) {
        this.channelSettings = channelSettings;
        this.objectMapper = objectMapper;
        this.emailEndpoint = emailEndpoint;
        this.emailFrom = emailFrom;
        this.smsEndpoint = smsEndpoint;
        this.webhookEndpoint = webhookEndpoint;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public DispatchOutcome dispatch(Notification notification) {
        try {
            return switch (notification.channel()) {
                case EMAIL -> sendEmail(notification);
                case SMS -> sendSms(notification);
                case WEBHOOK -> sendWebhook(notification);
            };
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            LOGGER.error("Dispatch interrupted for notification {} via {}", notification.notificationId(),
                    notification.channel(), ex);
            return DispatchOutcome.failure("Transport interrupted");
        } catch (IOException ex) {
            LOGGER.error("Failed to dispatch notification {} via {}: {}", notification.notificationId(),
                    notification.channel(), ex.getMessage(), ex);
            return DispatchOutcome.failure("Transport failure: " + ex.getMessage());
        }
    }

    private DispatchOutcome sendEmail(Notification notification) throws IOException, InterruptedException {
        if (!StringUtils.hasText(emailEndpoint) || !StringUtils.hasText(emailFrom)) {
            return DispatchOutcome.failure("Email transport not configured");
        }
        String recipient = resolveRecipient(notification.recipient(), channelSettings.emailRecipient());
        Map<String, Object> payload = new HashMap<>();
        payload.put("from", emailFrom);
        payload.put("to", recipient);
        payload.put("subject", "Workflow Notification");
        payload.put("body", notification.message());
        return invoke(endpointRequest(emailEndpoint, payload), notification, NotificationChannel.EMAIL);
    }

    private DispatchOutcome sendSms(Notification notification) throws IOException, InterruptedException {
        if (!StringUtils.hasText(smsEndpoint)) {
            return DispatchOutcome.failure("SMS transport not configured");
        }
        String recipient = resolveRecipient(notification.recipient(), channelSettings.smsRecipient());
        Map<String, Object> payload = Map.of(
                "to", recipient,
                "message", notification.message()
        );
        return invoke(endpointRequest(smsEndpoint, payload), notification, NotificationChannel.SMS);
    }

    private DispatchOutcome sendWebhook(Notification notification) throws IOException, InterruptedException {
        if (!StringUtils.hasText(webhookEndpoint)) {
            return DispatchOutcome.failure("Webhook transport not configured");
        }
        Map<String, Object> payload = Map.of(
                "workflowId", notification.workflowId().toString(),
                "notificationId", notification.notificationId().toString(),
                "recipient", notification.recipient(),
                "message", notification.message()
        );
        return invoke(endpointRequest(webhookEndpoint, payload), notification, NotificationChannel.WEBHOOK);
    }

    private HttpRequest endpointRequest(String endpoint, Map<String, Object> payload) throws IOException {
        String body = objectMapper.writeValueAsString(payload);
        return HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
    }

    private DispatchOutcome invoke(HttpRequest request,
                                   Notification notification,
                                   NotificationChannel channel) throws IOException, InterruptedException {
        HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            LOGGER.info("Dispatched notification {} via {}", notification.notificationId(), channel);
            return DispatchOutcome.success();
        }
        String reason = "Connector responded with status %d".formatted(response.statusCode());
        LOGGER.warn("Notification {} via {} failed: {}", notification.notificationId(), channel, reason);
        return DispatchOutcome.failure(reason);
    }

    private String resolveRecipient(String provided, String fallback) {
        if (StringUtils.hasText(provided)) {
            return provided;
        }
        return StringUtils.hasText(fallback) ? fallback : "unrouted";
    }
}
