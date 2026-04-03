package com.zero.event.dataaccess.race.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "RACE_POOL")
public class RacePoolEntity {

    @Id
    @Column(name = "POOL_ID", nullable = false)
    private UUID poolId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "RACE_ID", nullable = false)
    private RaceEntity race;

    @Column(name = "POOL_CODE", nullable = false)
    private String poolCode;

    @Column(name = "STATUS", nullable = false)
    private String status;

    public UUID getPoolId() {
        return poolId;
    }

    public void setPoolId(UUID poolId) {
        this.poolId = poolId;
    }

    public RaceEntity getRace() {
        return race;
    }

    public void setRace(RaceEntity race) {
        this.race = race;
    }

    public String getPoolCode() {
        return poolCode;
    }

    public void setPoolCode(String poolCode) {
        this.poolCode = poolCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
