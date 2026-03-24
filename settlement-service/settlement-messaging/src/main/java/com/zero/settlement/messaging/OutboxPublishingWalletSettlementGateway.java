package com.zero.settlement.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetSettledData;
import com.zero.common.domain.events.wallet.WalletCreditRequestedData;
import com.zero.settlement.dataaccess.OutboxEventEntity;
import com.zero.settlement.dataaccess.OutboxEventRepository;
import com.zero.settlement.domain.application.service.WalletSettlementGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Component
@Primary
class OutboxPublishingWalletSettlementGateway implements WalletSettlementGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxPublishingWalletSettlementGateway.class);
    private static final String AGGREGATE_TYPE = "WALLET";
    private static final String SOURCE = "settlement-service";
    private static final String EVENT_TYPE_WALLET_CREDIT_REQUESTED = "account.wallet.credit.requested.v1";
    private static final String SCHEMA_BASE = "https://schemas.zero-project.io/";
    private static final String SCHEMA_WALLET_CREDIT_REQUESTED = SCHEMA_BASE + "account.wallet.credit-requested.v1.json";
    private static final String REASON_PAYOUT = "SETTLEMENT_PAYOUT";
    private static final String REASON_REFUND = "SETTLEMENT_REFUND";

    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    OutboxPublishingWalletSettlementGateway(OutboxEventRepository outboxRepository,
                                            ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void requestPayout(EventEnvelope<BetSettledData> betSettled) {
        dispatch(betSettled, true);
    }

    @Override
    @Transactional
    public void requestRefund(EventEnvelope<BetSettledData> betSettled) {
        dispatch(betSettled, false);
    }

    private void dispatch(EventEnvelope<BetSettledData> betSettled, boolean payout) {
        BetSettledData data = betSettled.payload();
        if (!hasAccount(data)) {
            LOGGER.debug("Skipping wallet instruction for bet {} without accountId", data.betId());
            return;
        }

        BigDecimal amount = payout ? data.payoutAmount() : data.refundAmount();
        if (amount == null || amount.signum() <= 0) {
            return;
        }
        Instant requestedAt = Objects.requireNonNullElseGet(data.settledAt(), Instant::now);

        String requestId = deterministicRequestId(data, amount, payout ? REASON_PAYOUT : REASON_REFUND);

        String reason = payout ? REASON_PAYOUT : REASON_REFUND;
        WalletCreditRequestedData payload = new WalletCreditRequestedData(
                requestId,
                data.accountId(),
                data.accountId(),
                amount,
                data.currency(),
                data.betId(),
                reason,
                requestedAt,
                betSettled.eventId()
        );
        EventEnvelope<WalletCreditRequestedData> envelope = creditEnvelope(betSettled, data, payload, requestedAt);
        persist(envelope, aggregateId(payload.walletId(), payload.accountId(), payload.referenceId()));
    }

    private EventEnvelope<WalletCreditRequestedData> creditEnvelope(EventEnvelope<BetSettledData> betSettled,
                                                                    BetSettledData data,
                                                                    WalletCreditRequestedData payload,
                                                                    Instant occurredAt) {
        EventEnvelope.Builder<WalletCreditRequestedData> builder = EventEnvelope.<WalletCreditRequestedData>builder(
                        UUID.randomUUID().toString(),
                        EVENT_TYPE_WALLET_CREDIT_REQUESTED,
                        "v1",
                        occurredAt,
                        SOURCE,
                        payload)
                .correlationId(resolveCorrelationId(betSettled, data))
                .causationId(betSettled.eventId())
                .partitionKey(determinePartitionKey(payload.walletId(), payload.accountId()))
                .schemaRef(SCHEMA_WALLET_CREDIT_REQUESTED)
                .schemaVersion("1")
                .producedAt(Instant.now());
        builder.addMetadata("reason", payload.reason());
        if (payload.referenceId() != null) {
            builder.addMetadata("referenceId", payload.referenceId());
        }
        return builder.build();
    }

    private String resolveCorrelationId(EventEnvelope<BetSettledData> betSettled, BetSettledData data) {
        if (betSettled.correlationId() != null && !betSettled.correlationId().isBlank()) {
            return betSettled.correlationId();
        }
        if (data.ticketId() != null && !data.ticketId().isBlank()) {
            return data.ticketId();
        }
        return data.betId();
    }

    private void persist(EventEnvelope<?> envelope, String aggregateId) {
        try {
            OutboxEventEntity entity = new OutboxEventEntity();
            entity.setAggregateType(AGGREGATE_TYPE);
            entity.setAggregateId(aggregateId);
            entity.setEventType(envelope.eventType());
            entity.setTopic(KafkaTopics.WALLET_COMMANDS);
            entity.setPayload(objectMapper.writeValueAsString(envelope));
            entity.setHeaders(objectMapper.writeValueAsString(headers(envelope)));
            entity.setCreatedAt(resolveCreatedAt(envelope));
            outboxRepository.save(entity);
        } catch (JsonProcessingException ex) {
            LOGGER.error("Failed to serialise wallet instruction {}", envelope.eventType(), ex);
            throw new IllegalStateException("Unable to serialise wallet instruction for outbox", ex);
        }
    }

    private boolean hasAccount(BetSettledData data) {
        return data.accountId() != null && !data.accountId().isBlank();
    }

    private String determinePartitionKey(String walletId, String accountId) {
        if (walletId != null && !walletId.isBlank()) {
            return walletId;
        }
        if (accountId != null && !accountId.isBlank()) {
            return accountId;
        }
        return null;
    }

    private String aggregateId(String walletId, String accountId, String referenceId) {
        if (walletId != null && !walletId.isBlank()) {
            return walletId;
        }
        if (accountId != null && !accountId.isBlank()) {
            return accountId;
        }
        return referenceId != null && !referenceId.isBlank() ? referenceId : UUID.randomUUID().toString();
    }

    private String deterministicRequestId(BetSettledData data, BigDecimal amount, String reason) {
        String key = String.join(":",
                "settlement-wallet-request",
                Objects.requireNonNullElse(data.settlementId(), ""),
                data.betId(),
                Objects.requireNonNullElse(data.accountId(), ""),
                Objects.requireNonNullElse(data.currency(), ""),
                reason,
                amount.setScale(2, RoundingMode.HALF_UP).toPlainString());
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private Instant resolveCreatedAt(EventEnvelope<?> envelope) {
        return envelope.producedAt() != null ? envelope.producedAt() : envelope.occurredAt();
    }

    private Map<String, Object> headers(EventEnvelope<?> envelope) {
        Map<String, Object> headers = new LinkedHashMap<>();
        headers.put("eventId", envelope.eventId());
        headers.put("correlationId", envelope.correlationId());
        headers.put("causationId", envelope.causationId().orElse(null));
        headers.put("tenantId", envelope.tenantId().orElse(null));
        headers.put("partitionKey", envelope.partitionKey().orElse(null));
        headers.put("schemaRef", envelope.schemaRef().orElse(null));
        headers.put("schemaVersion", envelope.schemaVersion().orElse(null));
        if (!envelope.metadata().isEmpty()) {
            headers.put("metadata", envelope.metadata());
        }
        return headers;
    }
}
