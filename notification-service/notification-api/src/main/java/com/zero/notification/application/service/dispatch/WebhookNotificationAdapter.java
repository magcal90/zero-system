package com.zero.notification.application.service.dispatch;

import com.zero.notification.application.config.properties.NotificationChannelProperties;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.URI;
import java.util.Objects;

public class WebhookNotificationAdapter implements NotificationChannelAdapter {

    private static final Logger log = LoggerFactory.getLogger(WebhookNotificationAdapter.class);

    private final WebhookHttpClient webhookHttpClient;
    private final NotificationChannelProperties.WebhookProperties properties;

    public WebhookNotificationAdapter(WebhookHttpClient webhookHttpClient,
                                      NotificationChannelProperties.WebhookProperties properties) {
        this.webhookHttpClient = Objects.requireNonNull(webhookHttpClient, "webhookHttpClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.WEBHOOK;
    }

    @Override
    @Retryable(includes = NotificationDispatchException.class, maxRetries = 2, delay = 200)
    @ConcurrencyLimit(limit = 32)
    public void send(Notification notification) {
        try {
            validateConfiguration();
            webhookHttpClient.send(
                    URI.create(properties.getEndpoint()),
                    new WebhookPayload(
                            notification.workflowId().toString(),
                            notification.message(),
                            notification.recipient()));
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
