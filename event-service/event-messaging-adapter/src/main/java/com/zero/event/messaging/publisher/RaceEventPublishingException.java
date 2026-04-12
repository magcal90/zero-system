package com.zero.event.messaging.publisher;

public class RaceEventPublishingException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RaceEventPublishingException(String message, Throwable cause) {
        super(message, cause);
    }
}
