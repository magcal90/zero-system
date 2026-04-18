package com.zero.event.messaging.publisher;

import java.io.Serial;

public class RaceEventPublishingException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public RaceEventPublishingException(String message, Throwable cause) {
        super(message, cause);
    }
}
