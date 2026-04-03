package com.zero.notification.boot;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
class NotificationBootHttpClientConfiguration {

    @Bean
    WebClient.Builder webClientBuilder() {
        return WebClient.builder();
    }
}
