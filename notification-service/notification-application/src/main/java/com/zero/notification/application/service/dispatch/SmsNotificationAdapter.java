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

public class SmsNotificationAdapter implements NotificationChannelAdapter {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationAdapter.class);

    private final WebClient webClient;
    private final NotificationChannelProperties.SmsProperties properties;

    public SmsNotificationAdapter(WebClient webClient,
                                  NotificationChannelProperties.SmsProperties properties) {
        this.webClient = Objects.requireNonNull(webClient, "webClient must not be null");
        this.properties = Objects.requireNonNull(properties, "properties must not be null");
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.SMS;
    }

    @Override
    public void send(Notification notification) {
        try {
            validateConfiguration();
            webClient.post()
                    .uri(properties.getEndpoint())
                    .bodyValue(Map.of(
                            "to", notification.recipient(),
                            "message", notification.message()))
                    .retrieve()
                    .toBodilessEntity()
                    .block();
        } catch (WebClientResponseException e) {
            throw new NotificationDispatchException("SMS provider responded with status " + e.getStatusCode(), e);
        } catch (Exception e) {
            log.error("Unexpected error delivering SMS notification {}", notification.notificationId(), e);
            throw new NotificationDispatchException("SMS dispatch failed: " + e.getMessage(), e);
        }
    }

    private void validateConfiguration() {
        if (properties.getEndpoint() == null || properties.getEndpoint().isBlank()) {
            throw new NotificationDispatchException("SMS endpoint is not configured");
        }
    }
}
