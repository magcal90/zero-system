package com.zero.settlement.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "settlement_meeting_zone_mapping")
class MeetingZoneMappingEntity {

    @Id
    @Column(name = "mapping_id", nullable = false)
    private String mappingId;

    @Column(name = "meeting_code", nullable = false)
    private String meetingCode;

    @Column(name = "zone_code", nullable = false, length = 128)
    private String zoneCode;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    @Column(name = "effective_to")
    private Instant effectiveTo;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    protected MeetingZoneMappingEntity() {
    }

    MeetingZoneMappingEntity(String mappingId,
                             String meetingCode,
                             String zoneCode,
                             Instant effectiveFrom,
                             Instant effectiveTo,
                             boolean active,
                             Instant createdAt,
                             Instant updatedAt) {
        this.mappingId = mappingId;
        this.meetingCode = meetingCode;
        this.zoneCode = zoneCode;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    String getMeetingCode() {
        return meetingCode;
    }

    String getZoneCode() {
        return zoneCode;
    }

    Instant getEffectiveFrom() {
        return effectiveFrom;
    }

    Instant getEffectiveTo() {
        return effectiveTo;
    }

    boolean isActive() {
        return active;
    }
}
