package com.zero.settlement.domain.application.service.carryforward;

import java.util.List;
import java.util.Optional;

public interface PendingCarryForwardPoolEventRepository {

    Optional<PendingCarryForwardPoolEvent> findByRaceIdAndPoolType(String raceId, String poolType);

    List<PendingCarryForwardPoolEvent> findByRaceId(String raceId);

    void save(PendingCarryForwardPoolEvent event);

    void deleteByRaceIdAndPoolType(String raceId, String poolType);
}
