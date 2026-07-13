package com.zero.settlement.dataaccess;

import java.io.Serializable;
import java.util.Objects;

class PendingCarryForwardPoolEventId implements Serializable {

    private String raceId;
    private String poolType;

    protected PendingCarryForwardPoolEventId() {
    }

    PendingCarryForwardPoolEventId(String raceId, String poolType) {
        this.raceId = raceId;
        this.poolType = poolType;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PendingCarryForwardPoolEventId that)) {
            return false;
        }
        return Objects.equals(raceId, that.raceId) && Objects.equals(poolType, that.poolType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(raceId, poolType);
    }
}
