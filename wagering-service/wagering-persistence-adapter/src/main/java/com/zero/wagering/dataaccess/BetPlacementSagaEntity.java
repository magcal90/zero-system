package com.zero.wagering.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "wagering_bet_saga")
class BetPlacementSagaEntity {

    @Id
    private String requestId;

    @Column(nullable = false, unique = true)
    private String ticketId;

    private String correlationId;
    private String accountId;
    private String walletId;
    private String channel;
    private String currency;

    @Column(nullable = false, length = 48)
    private String status;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal totalStake;

    @Convert(converter = BetDescriptorListConverter.class)
    @Column(name = "bet_descriptors", columnDefinition = "TEXT")
    private List<PersistedBetDescriptor> betDescriptors;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant walletDebitedAt;

    @Column(length = 128)
    private String failureReason;

    protected BetPlacementSagaEntity() {
    }

    BetPlacementSagaEntity(String requestId,
                           String ticketId,
                           String correlationId,
                           String accountId,
                           String walletId,
                           String channel,
                           String currency,
                           String status,
                           BigDecimal totalStake,
                           List<PersistedBetDescriptor> betDescriptors,
                           Instant createdAt,
                           Instant updatedAt,
                           Instant walletDebitedAt,
                           String failureReason) {
        this.requestId = requestId;
        this.ticketId = ticketId;
        this.correlationId = correlationId;
        this.accountId = accountId;
        this.walletId = walletId;
        this.channel = channel;
        this.currency = currency;
        this.status = status;
        this.totalStake = totalStake;
        this.betDescriptors = betDescriptors;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.walletDebitedAt = walletDebitedAt;
        this.failureReason = failureReason;
    }

    String getRequestId() {
        return requestId;
    }

    String getTicketId() {
        return ticketId;
    }

    String getCorrelationId() {
        return correlationId;
    }

    String getAccountId() {
        return accountId;
    }

    String getWalletId() {
        return walletId;
    }

    String getChannel() {
        return channel;
    }

    String getCurrency() {
        return currency;
    }

    String getStatus() {
        return status;
    }

    BigDecimal getTotalStake() {
        return totalStake;
    }

    List<PersistedBetDescriptor> getBetDescriptors() {
        return betDescriptors;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }

    Instant getWalletDebitedAt() {
        return walletDebitedAt;
    }

    String getFailureReason() {
        return failureReason;
    }
}
