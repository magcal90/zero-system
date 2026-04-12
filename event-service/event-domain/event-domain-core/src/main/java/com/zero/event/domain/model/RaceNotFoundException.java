package com.zero.event.domain.model;

import java.util.UUID;

public class RaceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RaceNotFoundException(UUID raceId) {
        super("Race %s not found".formatted(raceId));
    }
}
