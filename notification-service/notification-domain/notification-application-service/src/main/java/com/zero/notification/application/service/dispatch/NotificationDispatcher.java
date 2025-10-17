package com.zero.notification.application.service.dispatch;

import com.zero.notification.domain.model.Notification;

/**
 * Abstraction allowing the application service to delegate delivery to channel-specific adapters.
 */
public interface NotificationDispatcher {

    DispatchOutcome dispatch(Notification notification);

    record DispatchOutcome(boolean successful, String failureReason) {
        public static DispatchOutcome success() {
            return new DispatchOutcome(true, null);
        }

        public static DispatchOutcome failure(String reason) {
            return new DispatchOutcome(false, reason);
        }
    }
}
