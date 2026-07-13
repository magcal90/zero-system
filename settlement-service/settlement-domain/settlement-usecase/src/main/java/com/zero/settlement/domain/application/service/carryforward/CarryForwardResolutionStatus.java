package com.zero.settlement.domain.application.service.carryforward;

public enum CarryForwardResolutionStatus {
    RESOLVED_NEXT_RACE_SAME_MEETING,
    RESOLVED_NEXT_RACE_SAME_ZONE,
    PENDING_EXTERNAL_ANNOUNCEMENT,
    NO_TARGET_FOUND
}
