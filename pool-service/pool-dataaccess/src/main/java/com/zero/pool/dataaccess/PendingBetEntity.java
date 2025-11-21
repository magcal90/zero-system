package com.zero.pool.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "pool_pending_bet")
class PendingBetEntity {

    @Id
    @Column(name = "bet_id", nullable = false, length = 64)
    private String betId;

    @Lob
    @Column(nullable = false)
    private String payload;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PendingBetEntity() {
    }

    PendingBetEntity(String betId, String payload, Instant createdAt) {
        this.betId = betId;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    String getBetId() {
        return betId;
    }

    String getPayload() {
        return payload;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
