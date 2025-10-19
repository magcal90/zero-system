package com.zero.event.domain.model;

import java.util.UUID;

public class RaceNotFoundException extends RuntimeException {
    public RaceNotFoundException(UUID raceId) {
        super("Race %s not found".formatted(raceId));
    }
}
