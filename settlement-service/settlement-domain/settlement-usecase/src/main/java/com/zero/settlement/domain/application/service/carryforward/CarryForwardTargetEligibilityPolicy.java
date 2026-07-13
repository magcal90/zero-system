package com.zero.settlement.domain.application.service.carryforward;

import java.util.EnumSet;
import java.util.Set;

public class CarryForwardTargetEligibilityPolicy {

    private static final Set<CarryForwardRaceStatus> ELIGIBLE_STATUSES = EnumSet.of(
            CarryForwardRaceStatus.SCHEDULED,
            CarryForwardRaceStatus.OPEN,
            CarryForwardRaceStatus.AVAILABLE
    );

    public boolean isEligible(CarryForwardTargetRequest request, CarryForwardRaceCandidate candidate) {
        if (request.sourceRaceId().equals(candidate.raceId())) {
            return false;
        }
        if (!isAfterSourceRace(request, candidate)) {
            return false;
        }
        if (!candidate.availablePoolTypes().contains(request.poolType())) {
            return false;
        }
        return ELIGIBLE_STATUSES.contains(candidate.raceStatus());
    }

    private boolean isAfterSourceRace(CarryForwardTargetRequest request, CarryForwardRaceCandidate candidate) {
        int timeComparison = candidate.scheduledStartTime().compareTo(request.sourceScheduledStartTime());
        if (timeComparison > 0) {
            return true;
        }
        return timeComparison == 0 && candidate.raceNumber() > request.sourceRaceNumber();
    }
}
