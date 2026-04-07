package com.zero.notification.boot;

import com.zero.notification.application.service.dispatch.WebhookHttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
class NotificationBootHttpClientConfiguration {

    @Bean
    WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }

    @Bean
    WebhookHttpClient webhookHttpClient(WebClient.Builder webClientBuilder) {
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(WebClientAdapter.create(webClientBuilder.build()))
                .build();
        return factory.createClient(WebhookHttpClient.class);
    }
}
