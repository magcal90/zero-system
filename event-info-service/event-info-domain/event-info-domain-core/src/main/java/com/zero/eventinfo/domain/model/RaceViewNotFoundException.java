package com.zero.eventinfo.domain.model;

import java.util.UUID;

public class RaceViewNotFoundException extends RuntimeException {
    public RaceViewNotFoundException(UUID raceId) {
        super("Race view %s not found".formatted(raceId));
    }
}
