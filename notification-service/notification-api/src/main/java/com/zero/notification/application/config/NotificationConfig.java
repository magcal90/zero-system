package com.zero.notification.application.config;

import com.zero.notification.application.config.properties.NotificationChannelProperties;
import com.zero.notification.application.port.output.NotificationEventPublisher;
import com.zero.notification.application.service.NotificationService;
import com.zero.notification.application.service.dispatch.DefaultNotificationDispatcher;
import com.zero.notification.application.service.dispatch.EmailNotificationAdapter;
import com.zero.notification.application.service.dispatch.NotificationChannelAdapter;
import com.zero.notification.application.service.dispatch.NotificationDispatcher;
import com.zero.notification.application.service.dispatch.SmsNotificationAdapter;
import com.zero.notification.application.service.dispatch.WebhookHttpClient;
import com.zero.notification.application.service.dispatch.WebhookNotificationAdapter;
import com.zero.notification.domain.spi.NotificationIdempotencyRepository;
import com.zero.notification.domain.spi.NotificationRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

@Configuration
@EnableResilientMethods
public class NotificationConfig {

    @Bean
    public NotificationService notificationService(NotificationRepository notificationRepository,
                                                   NotificationIdempotencyRepository notificationIdempotencyRepository,
                                                   NotificationEventPublisher notificationEventPublisher,
                                                   NotificationDispatcher notificationDispatcher) {
        return new NotificationService(notificationRepository,
                notificationIdempotencyRepository,
                notificationEventPublisher,
                notificationDispatcher);
    }

    @Bean
    public NotificationDispatcher notificationDispatcher(List<NotificationChannelAdapter> adapters) {
        return new DefaultNotificationDispatcher(adapters);
    }

    @Bean
    public NotificationChannelAdapter emailNotificationAdapter(WebClient.Builder builder,
                                                               NotificationChannelProperties properties) {
        return new EmailNotificationAdapter(builder.build(), properties.email());
    }

    @Bean
    public NotificationChannelAdapter smsNotificationAdapter(WebClient.Builder builder,
                                                             NotificationChannelProperties properties) {
        return new SmsNotificationAdapter(builder.build(), properties.sms());
    }

    @Bean
    public NotificationChannelAdapter webhookNotificationAdapter(WebhookHttpClient webhookHttpClient,
                                                                 NotificationChannelProperties properties) {
        return new WebhookNotificationAdapter(webhookHttpClient, properties.webhook());
    }
}
