package com.zero.event.dataaccess.race.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "RACE")
public class RaceEntity {

    @Id
    @Column(name = "RACE_ID", nullable = false)
    private UUID raceId;

    @Column(name = "MEETING_ID", nullable = false)
    private UUID meetingId;

    @Column(name = "RACE_NUMBER", nullable = false)
    private int raceNumber;

    @Column(name = "SCHEDULED_START_TIME", nullable = false)
    private OffsetDateTime scheduledStartTime;

    @Column(name = "MEETING_NAME")
    private String meetingName;

    @Column(name = "VENUE")
    private String venue;

    @Column(name = "STATUS", nullable = false)
    private String status;

    @Column(name = "CREATED_AT", nullable = false)
    private Instant createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;

    @Column(name = "OFFICIAL_OUTCOME")
    private String officialOutcome;

    @Column(name = "RESULT_PUBLISHED_AT")
    private Instant resultPublishedAt;

    @Column(name = "RESULT_SOURCE")
    private String resultSource;

    @Column(name = "RESULT_REMARKS")
    private String resultRemarks;

    @Column(name = "CANCELLATION_REASON")
    private String cancellationReason;

    @OneToMany(mappedBy = "race",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER)
    private List<RacePoolEntity> pools = new ArrayList<>();

    public UUID getRaceId() {
        return raceId;
    }

    public void setRaceId(UUID raceId) {
        this.raceId = raceId;
    }

    public UUID getMeetingId() {
        return meetingId;
    }

    public void setMeetingId(UUID meetingId) {
        this.meetingId = meetingId;
    }

    public int getRaceNumber() {
        return raceNumber;
    }

    public void setRaceNumber(int raceNumber) {
        this.raceNumber = raceNumber;
    }

    public OffsetDateTime getScheduledStartTime() {
        return scheduledStartTime;
    }

    public void setScheduledStartTime(OffsetDateTime scheduledStartTime) {
        this.scheduledStartTime = scheduledStartTime;
    }

    public String getMeetingName() {
        return meetingName;
    }

    public void setMeetingName(String meetingName) {
        this.meetingName = meetingName;
    }

    public String getVenue() {
        return venue;
    }

    public void setVenue(String venue) {
        this.venue = venue;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getOfficialOutcome() {
        return officialOutcome;
    }

    public void setOfficialOutcome(String officialOutcome) {
        this.officialOutcome = officialOutcome;
    }

    public Instant getResultPublishedAt() {
        return resultPublishedAt;
    }

    public void setResultPublishedAt(Instant resultPublishedAt) {
        this.resultPublishedAt = resultPublishedAt;
    }

    public String getResultSource() {
        return resultSource;
    }

    public void setResultSource(String resultSource) {
        this.resultSource = resultSource;
    }

    public String getResultRemarks() {
        return resultRemarks;
    }

    public void setResultRemarks(String resultRemarks) {
        this.resultRemarks = resultRemarks;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    public List<RacePoolEntity> getPools() {
        return pools;
    }

    public void setPools(List<RacePoolEntity> pools) {
        this.pools.clear();
        if (pools != null) {
            pools.forEach(this::addPool);
        }
    }

    public void addPool(RacePoolEntity poolEntity) {
        poolEntity.setRace(this);
        pools.add(poolEntity);
    }

    public void removePool(RacePoolEntity poolEntity) {
        pools.remove(poolEntity);
        poolEntity.setRace(null);
    }
}
