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

public class EmailNotificationAdapter implements NotificationChannelAdapter {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationAdapter.class);

    private final WebClient webClient;
    private final NotificationChannelProperties.EmailProperties properties;

    public EmailNotificationAdapter(WebClient webClient,
                                    NotificationChannelProperties.EmailProperties properties) {
        this.webClient = Objects.requireNonNull(webClient, "webClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(Notification notification) {
        try {
            validateConfiguration();
            webClient.post()
                    .uri(properties.getEndpoint())
                    .bodyValue(Map.of(
                            "from", properties.getFrom(),
                            "to", notification.recipient(),
                            "subject", "Workflow Notification",
                            "body", notification.message()))
                    .retrieve()
                    .toBodilessEntity()
                    .block();
        } catch (WebClientResponseException e) {
            throw new NotificationDispatchException("Email provider responded with status " + e.getStatusCode(), e);
        } catch (Exception e) {
            log.error("Unexpected error delivering email notification {}", notification.notificationId(), e);
            throw new NotificationDispatchException("Email dispatch failed: " + e.getMessage(), e);
        }
    }

    private void validateConfiguration() {
        if (properties.getEndpoint() == null || properties.getEndpoint().isBlank()) {
            throw new NotificationDispatchException("Email endpoint is not configured");
        }
        if (properties.getFrom() == null || properties.getFrom().isBlank()) {
            throw new NotificationDispatchException("Email sender address is not configured");
        }
    }
}
