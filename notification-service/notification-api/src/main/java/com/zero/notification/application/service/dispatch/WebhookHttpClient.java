package com.zero.notification.application.service.dispatch;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

import java.net.URI;

@HttpExchange
public interface WebhookHttpClient {

    @PostExchange
    void send(URI endpoint, @RequestBody WebhookPayload payload);
}
