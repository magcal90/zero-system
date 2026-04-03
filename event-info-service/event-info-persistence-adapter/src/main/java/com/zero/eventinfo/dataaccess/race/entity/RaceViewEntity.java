package com.zero.eventinfo.dataaccess.race.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "RACE_VIEW")
public class RaceViewEntity {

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

    @Enumerated(EnumType.STRING)
    @Column(name = "PHASE", nullable = false)
    private com.zero.eventinfo.domain.model.RacePhase phase;

    @Column(name = "OPENED_AT")
    private Instant openedAt;

    @Column(name = "CLOSED_AT")
    private Instant closedAt;

    @Column(name = "CANCELLED_AT")
    private Instant cancelledAt;

    @Column(name = "CANCELLATION_REASON")
    private String cancellationReason;

    @Column(name = "OFFICIAL_OUTCOME")
    private String officialOutcome;

    @Column(name = "RESULT_PUBLISHED_AT")
    private Instant resultPublishedAt;

    @Column(name = "TOTAL_STAKE_CENTS", nullable = false)
    private long totalStakeCents;

    @Column(name = "TOTAL_PAYOUT_CENTS", nullable = false)
    private long totalPayoutCents;

    @Column(name = "TOTAL_WALLET_CREDITS_CENTS", nullable = false)
    private long totalWalletCreditsCents;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "race", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<RacePoolViewEntity> pools = new ArrayList<>();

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

    public com.zero.eventinfo.domain.model.RacePhase getPhase() {
        return phase;
    }

    public void setPhase(com.zero.eventinfo.domain.model.RacePhase phase) {
        this.phase = phase;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public void setOpenedAt(Instant openedAt) {
        this.openedAt = openedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(Instant cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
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

    public long getTotalStakeCents() {
        return totalStakeCents;
    }

    public void setTotalStakeCents(long totalStakeCents) {
        this.totalStakeCents = totalStakeCents;
    }

    public long getTotalPayoutCents() {
        return totalPayoutCents;
    }

    public void setTotalPayoutCents(long totalPayoutCents) {
        this.totalPayoutCents = totalPayoutCents;
    }

    public long getTotalWalletCreditsCents() {
        return totalWalletCreditsCents;
    }

    public void setTotalWalletCreditsCents(long totalWalletCreditsCents) {
        this.totalWalletCreditsCents = totalWalletCreditsCents;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public List<RacePoolViewEntity> getPools() {
        return pools;
    }

    public void setPools(List<RacePoolViewEntity> pools) {
        this.pools.clear();
        if (pools != null) {
            pools.forEach(this::addPool);
        }
    }

    public void addPool(RacePoolViewEntity entity) {
        entity.setRace(this);
        pools.add(entity);
    }
}
