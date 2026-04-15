package com.zero.notification.application.service.dispatch;

import com.zero.notification.application.config.properties.NotificationChannelProperties;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class WebhookNotificationAdapterTest {

    @Test
    void sendsWebhookPayloadToConfiguredEndpoint() throws Exception {
        WebhookHttpClient httpClient = mock(WebhookHttpClient.class);
        String endpoint = "http://127.0.0.1:8080/hook";
        NotificationChannelProperties.WebhookProperties properties = new NotificationChannelProperties.WebhookProperties();
        properties.setEndpoint(endpoint);
        WebhookNotificationAdapter adapter = new WebhookNotificationAdapter(httpClient, properties);

        Notification notification = Notification.schedule(
                UUID.randomUUID(),
                NotificationChannel.WEBHOOK,
                "ops-team",
                "workflow completed",
                Instant.now()
        );

        adapter.send(notification);

        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<WebhookPayload> payloadCaptor = ArgumentCaptor.forClass(WebhookPayload.class);
        verify(httpClient).send(uriCaptor.capture(), payloadCaptor.capture());

        assertThat(uriCaptor.getValue()).isEqualTo(URI.create(endpoint));
        assertThat(payloadCaptor.getValue().workflowId()).isEqualTo(notification.workflowId().toString());
        assertThat(payloadCaptor.getValue().message()).isEqualTo("workflow completed");
        assertThat(payloadCaptor.getValue().recipient()).isEqualTo("ops-team");
    }

    @Test
    void failsWhenEndpointIsMissing() {
        WebhookHttpClient httpClient = mock(WebhookHttpClient.class);
        NotificationChannelProperties.WebhookProperties properties = new NotificationChannelProperties.WebhookProperties();
        properties.setEndpoint("");
        WebhookNotificationAdapter adapter = new WebhookNotificationAdapter(httpClient, properties);
        Notification notification = Notification.schedule(
                UUID.randomUUID(),
                NotificationChannel.WEBHOOK,
                "ops-team",
                "workflow failed",
                Instant.now()
        );

        assertThatExceptionOfType(NotificationDispatchException.class).isThrownBy(() -> adapter.send(notification));
        verifyNoInteractions(httpClient);
    }
}
