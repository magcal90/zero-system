package com.zero.notification.messaging;

import com.zero.notification.application.service.dispatch.NotificationDispatcher;
import com.zero.notification.domain.model.Notification;
import org.springframework.stereotype.Component;

/**
 * Default dispatcher placeholder: messaging module simply flags dispatch as successful; actual
 * delivery happens inside the application connectors.
 */
@Component
class MessagingNotificationDispatcher implements NotificationDispatcher {

    @Override
    public DispatchOutcome dispatch(Notification notification) {
        return DispatchOutcome.success();
    }
}
