package com.zero.notification.application.service.dispatch;

public class NotificationDispatchException extends RuntimeException {
    public NotificationDispatchException(String message) {
        super(message);
    }

    public NotificationDispatchException(String message, Throwable cause) {
        super(message, cause);
    }
}
