package com.zero.wagering.dataaccess;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "wagering_ticket")
public class TicketEntity {

    @Id
    private String ticketId;

    private String requestId;
    private String correlationId;
    private String accountId;
    private String channel;
    private String currency;

    private Instant createdAt;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(nullable = false)
    private int acceptedCount;

    @Column(nullable = false)
    private int rejectedCount;

    @Convert(converter = PersistedBetListConverter.class)
    @Column(name = "accepted_bets", columnDefinition = "TEXT")
    private List<PersistedBet> acceptedBets;

    protected TicketEntity() {
    }

    TicketEntity(String ticketId,
                 String requestId,
                 String correlationId,
                 String accountId,
                 String channel,
                 String currency,
                 Instant createdAt,
                 String status,
                 int acceptedCount,
                 int rejectedCount,
                 List<PersistedBet> acceptedBets) {
        this.ticketId = ticketId;
        this.requestId = requestId;
        this.correlationId = correlationId;
        this.accountId = accountId;
        this.channel = channel;
        this.currency = currency;
        this.createdAt = createdAt;
        this.status = status;
        this.acceptedCount = acceptedCount;
        this.rejectedCount = rejectedCount;
        this.acceptedBets = acceptedBets;
    }

    String getTicketId() {
        return ticketId;
    }

    String getRequestId() {
        return requestId;
    }

    String getCorrelationId() {
        return correlationId;
    }

    String getAccountId() {
        return accountId;
    }

    String getChannel() {
        return channel;
    }

    String getCurrency() {
        return currency;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    String getStatus() {
        return status;
    }

    int getAcceptedCount() {
        return acceptedCount;
    }

    int getRejectedCount() {
        return rejectedCount;
    }

    List<PersistedBet> getAcceptedBets() {
        return acceptedBets;
    }
}
