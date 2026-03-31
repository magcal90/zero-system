package com.zero.notification.application.port.output;

import com.zero.notification.domain.event.NotificationDomainEvent;

import java.util.List;

public interface NotificationEventPublisher {
    void publishAll(List<NotificationDomainEvent> events);
}
