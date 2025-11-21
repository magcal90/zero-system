package com.zero.wagering.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "wagering_idempotency")
class IdempotencyRecordEntity {

    @EmbeddedId
    private IdempotencyRecordId id;

    @Column(name = "ticket_id", length = 64)
    private String ticketId;

    @Column(name = "status", length = 32)
    private String status;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected IdempotencyRecordEntity() {
    }

    IdempotencyRecordEntity(IdempotencyRecordId id,
                            String ticketId,
                            String status,
                            Instant expiresAt,
                            Instant updatedAt) {
        this.id = id;
        this.ticketId = ticketId;
        this.status = status;
        this.expiresAt = expiresAt;
        this.updatedAt = updatedAt;
    }

    IdempotencyRecordId getId() {
        return id;
    }

    String getTicketId() {
        return ticketId;
    }

    void setTicketId(String ticketId) {
        this.ticketId = ticketId;
    }

    String getStatus() {
        return status;
    }

    void setStatus(String status) {
        this.status = status;
    }

    Instant getExpiresAt() {
        return expiresAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
