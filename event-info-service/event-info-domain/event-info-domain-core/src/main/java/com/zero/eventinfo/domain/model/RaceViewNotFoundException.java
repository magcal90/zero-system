package com.zero.eventinfo.domain.model;

import java.io.Serial;
import java.util.UUID;

public class RaceViewNotFoundException extends RuntimeException {
    @Serial
    private static final long serialVersionUID = 1L;

    public RaceViewNotFoundException(UUID raceId) {
        super("Race view %s not found".formatted(raceId));
    }
}
