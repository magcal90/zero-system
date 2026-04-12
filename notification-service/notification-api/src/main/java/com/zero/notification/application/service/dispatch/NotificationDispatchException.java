package com.zero.notification.application.service.dispatch;

public class NotificationDispatchException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NotificationDispatchException(String message) {
        super(message);
    }

    public NotificationDispatchException(String message, Throwable cause) {
        super(message, cause);
    }
}
