package com.zero.wallet.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "wallet_adjustment_processing")
class AdjustmentProcessingEntity {

    @Id
    @Column(name = "adjustment_identity")
    private String adjustmentIdentity;

    @Column(name = "wallet_id", nullable = false)
    private String walletId;

    @Column(name = "adjustment_event_id", nullable = false)
    private String adjustmentEventId;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected AdjustmentProcessingEntity() {
    }

    AdjustmentProcessingEntity(String adjustmentIdentity,
                               String walletId,
                               String adjustmentEventId,
                               Instant processedAt) {
        this.adjustmentIdentity = adjustmentIdentity;
        this.walletId = walletId;
        this.adjustmentEventId = adjustmentEventId;
        this.processedAt = processedAt;
    }
}

