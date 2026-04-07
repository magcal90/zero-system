package com.zero.notification.application.service.dispatch;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.zero.notification.application.config.properties.NotificationChannelProperties;
import com.zero.notification.domain.model.Notification;
import com.zero.notification.domain.model.NotificationChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class WebhookNotificationAdapterTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsWebhookPayloadToConfiguredEndpoint() throws Exception {
        AtomicReference<String> payloadRef = new AtomicReference<>();
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/hook", exchange -> handle(exchange, payloadRef));
        server.start();

        String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/hook";
        NotificationChannelProperties.WebhookProperties properties = new NotificationChannelProperties.WebhookProperties();
        properties.setEndpoint(endpoint);
        WebhookNotificationAdapter adapter = new WebhookNotificationAdapter(httpClient(), properties);

        Notification notification = Notification.schedule(
                UUID.randomUUID(),
                NotificationChannel.WEBHOOK,
                "ops-team",
                "workflow completed",
                Instant.now()
        );

        adapter.send(notification);

        String body = payloadRef.get();
        assertThat(body != null && body.contains("\"workflowId\"")).as("webhook payload should contain workflowId").isTrue();
        assertThat(body.contains("\"message\":\"workflow completed\"")).as("webhook payload should contain message").isTrue();
    }

    @Test
    void failsWhenEndpointIsMissing() {
        NotificationChannelProperties.WebhookProperties properties = new NotificationChannelProperties.WebhookProperties();
        properties.setEndpoint("");
        WebhookNotificationAdapter adapter = new WebhookNotificationAdapter(httpClient(), properties);
        Notification notification = Notification.schedule(
                UUID.randomUUID(),
                NotificationChannel.WEBHOOK,
                "ops-team",
                "workflow failed",
                Instant.now()
        );

        assertThatExceptionOfType(NotificationDispatchException.class).isThrownBy(() -> adapter.send(notification));
    }

    private static void handle(HttpExchange exchange, AtomicReference<String> payloadRef) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            String body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            payloadRef.set(body);
        }
        exchange.sendResponseHeaders(200, -1);
        exchange.close();
    }

    private static WebhookHttpClient httpClient() {
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(WebClientAdapter.create(WebClient.builder().build()))
                .build();
        return factory.createClient(WebhookHttpClient.class);
    }
}
