package com.zero.notification.application.service.dispatch;

import java.io.Serial;

public class NotificationDispatchException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public NotificationDispatchException(String message) {
        super(message);
    }

    public NotificationDispatchException(String message, Throwable cause) {
        super(message, cause);
    }
}
