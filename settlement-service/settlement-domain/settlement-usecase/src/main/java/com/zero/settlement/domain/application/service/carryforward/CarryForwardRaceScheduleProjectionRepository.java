package com.zero.settlement.domain.application.service.carryforward;

import java.util.Optional;

public interface CarryForwardRaceScheduleProjectionRepository {

    Optional<CarryForwardRaceScheduleProjection> findByRaceId(String raceId);

    void save(CarryForwardRaceScheduleProjection projection);
}
