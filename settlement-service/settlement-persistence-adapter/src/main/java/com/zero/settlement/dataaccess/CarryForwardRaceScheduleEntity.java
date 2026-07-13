package com.zero.settlement.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "settlement_carry_forward_race_schedule")
class CarryForwardRaceScheduleEntity {

    @Id
    @Column(name = "race_id", nullable = false)
    private String raceId;

    @Column(name = "meeting_id", nullable = false)
    private String meetingId;

    @Column(name = "meeting_code", nullable = false)
    private String meetingCode;

    @Column(name = "zone_code", nullable = false, length = 128)
    private String zoneCode;

    @Column(name = "race_number", nullable = false)
    private int raceNumber;

    @Column(name = "scheduled_start_time", nullable = false)
    private Instant scheduledStartTime;

    @Column(name = "race_status", nullable = false, length = 64)
    private String raceStatus;

    @Convert(converter = StringListConverter.class)
    @Column(name = "offered_pool_codes", length = 1000)
    private List<String> offeredPoolCodes;

    @Convert(converter = StringListConverter.class)
    @Column(name = "unavailable_pool_codes", length = 1000)
    private List<String> unavailablePoolCodes;

    @Column(name = "race_facts_updated_at", nullable = false)
    private Instant raceFactsUpdatedAt;

    @Column(name = "pool_facts_updated_at")
    private Instant poolFactsUpdatedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CarryForwardRaceScheduleEntity() {
    }

    CarryForwardRaceScheduleEntity(String raceId,
                                   String meetingId,
                                   String meetingCode,
                                   String zoneCode,
                                   int raceNumber,
                                   Instant scheduledStartTime,
                                   String raceStatus,
                                   List<String> offeredPoolCodes,
                                   List<String> unavailablePoolCodes,
                                   Instant raceFactsUpdatedAt,
                                   Instant poolFactsUpdatedAt,
                                   Instant updatedAt) {
        this.raceId = raceId;
        this.meetingId = meetingId;
        this.meetingCode = meetingCode;
        this.zoneCode = zoneCode;
        this.raceNumber = raceNumber;
        this.scheduledStartTime = scheduledStartTime;
        this.raceStatus = raceStatus;
        this.offeredPoolCodes = offeredPoolCodes;
        this.unavailablePoolCodes = unavailablePoolCodes;
        this.raceFactsUpdatedAt = raceFactsUpdatedAt;
        this.poolFactsUpdatedAt = poolFactsUpdatedAt;
        this.updatedAt = updatedAt;
    }

    String getRaceId() {
        return raceId;
    }

    String getMeetingId() {
        return meetingId;
    }

    String getMeetingCode() {
        return meetingCode;
    }

    String getZoneCode() {
        return zoneCode;
    }

    int getRaceNumber() {
        return raceNumber;
    }

    Instant getScheduledStartTime() {
        return scheduledStartTime;
    }

    String getRaceStatus() {
        return raceStatus;
    }

    List<String> getOfferedPoolCodes() {
        return offeredPoolCodes == null ? List.of() : offeredPoolCodes;
    }

    List<String> getUnavailablePoolCodes() {
        return unavailablePoolCodes == null ? List.of() : unavailablePoolCodes;
    }

    Instant getRaceFactsUpdatedAt() {
        return raceFactsUpdatedAt;
    }

    Instant getPoolFactsUpdatedAt() {
        return poolFactsUpdatedAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
