package com.zero.notification.application.service.dispatch;

import com.zero.notification.application.config.properties.NotificationChannelProperties;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Map;
import java.util.Objects;

public class WebhookNotificationAdapter implements NotificationChannelAdapter {

    private static final Logger log = LoggerFactory.getLogger(WebhookNotificationAdapter.class);

    private final WebClient webClient;
    private final NotificationChannelProperties.WebhookProperties properties;

    public WebhookNotificationAdapter(WebClient webClient,
                                      NotificationChannelProperties.WebhookProperties properties) {
        this.webClient = Objects.requireNonNull(webClient, "webClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.WEBHOOK;
    }

    @Override
    public void send(Notification notification) {
        try {
            validateConfiguration();
            webClient.post()
                    .uri(properties.getEndpoint())
                    .bodyValue(Map.of(
                            "workflowId", notification.workflowId(),
                            "message", notification.message(),
                            "recipient", notification.recipient()))
                    .retrieve()
                    .toBodilessEntity()
                    .block();
        } catch (WebClientResponseException e) {
            throw new NotificationDispatchException("Webhook endpoint responded with status " + e.getStatusCode(), e);
        } catch (Exception e) {
            log.error("Unexpected error delivering webhook notification {}", notification.notificationId(), e);
            throw new NotificationDispatchException("Webhook dispatch failed: " + e.getMessage(), e);
        }
    }

    private void validateConfiguration() {
        if (properties.getEndpoint() == null || properties.getEndpoint().isBlank()) {
            throw new NotificationDispatchException("Webhook endpoint is not configured");
        }
    }
}
