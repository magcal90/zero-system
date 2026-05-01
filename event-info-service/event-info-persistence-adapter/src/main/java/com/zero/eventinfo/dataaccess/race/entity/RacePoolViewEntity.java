package com.zero.eventinfo.dataaccess.race.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "POOL_VIEW")
public class RacePoolViewEntity {

    @Id
    @Column(name = "POOL_ID", nullable = false)
    private UUID poolId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "RACE_ID", nullable = false)
    private RaceViewEntity race;

    @Column(name = "POOL_CODE", nullable = false)
    private String poolCode;

    @Column(name = "TOTAL_STAKE_CENTS", nullable = false)
    private long totalStakeCents;

    @Column(name = "TOTALS_UPDATED_AT")
    private Instant totalsUpdatedAt;

    @Column(name = "DECLARED_DIVIDEND_CENTS", nullable = false)
    private long declaredDividendCents;

    @Column(name = "DECLARED_DIVIDEND_AT")
    private Instant declaredDividendAt;

    @Column(name = "SETTLED_PAYOUT_CENTS", nullable = false)
    private long settledPayoutCents;

    @Column(name = "SETTLEMENT_UPDATED_AT")
    private Instant settlementUpdatedAt;

    @Convert(converter = SelectionTotalsCentsConverter.class)
    @Column(name = "SELECTION_TOTALS_CENTS", columnDefinition = "TEXT")
    private Map<String, Long> selectionTotalsCents = new LinkedHashMap<>();

    public UUID getPoolId() {
        return poolId;
    }

    public void setPoolId(UUID poolId) {
        this.poolId = poolId;
    }

    public RaceViewEntity getRace() {
        return race;
    }

    public void setRace(RaceViewEntity race) {
        this.race = race;
    }

    public String getPoolCode() {
        return poolCode;
    }

    public void setPoolCode(String poolCode) {
        this.poolCode = poolCode;
    }

    public long getTotalStakeCents() {
        return totalStakeCents;
    }

    public void setTotalStakeCents(long totalStakeCents) {
        this.totalStakeCents = totalStakeCents;
    }

    public Instant getTotalsUpdatedAt() {
        return totalsUpdatedAt;
    }

    public void setTotalsUpdatedAt(Instant totalsUpdatedAt) {
        this.totalsUpdatedAt = totalsUpdatedAt;
    }

    public long getDeclaredDividendCents() {
        return declaredDividendCents;
    }

    public void setDeclaredDividendCents(long declaredDividendCents) {
        this.declaredDividendCents = declaredDividendCents;
    }

    public Instant getDeclaredDividendAt() {
        return declaredDividendAt;
    }

    public void setDeclaredDividendAt(Instant declaredDividendAt) {
        this.declaredDividendAt = declaredDividendAt;
    }

    public long getSettledPayoutCents() {
        return settledPayoutCents;
    }

    public void setSettledPayoutCents(long settledPayoutCents) {
        this.settledPayoutCents = settledPayoutCents;
    }

    public Instant getSettlementUpdatedAt() {
        return settlementUpdatedAt;
    }

    public void setSettlementUpdatedAt(Instant settlementUpdatedAt) {
        this.settlementUpdatedAt = settlementUpdatedAt;
    }

    public Map<String, Long> getSelectionTotalsCents() {
        return selectionTotalsCents == null ? Map.of() : selectionTotalsCents;
    }

    public void setSelectionTotalsCents(Map<String, Long> selectionTotalsCents) {
        this.selectionTotalsCents = selectionTotalsCents == null ? new LinkedHashMap<>() : new LinkedHashMap<>(selectionTotalsCents);
    }
}
