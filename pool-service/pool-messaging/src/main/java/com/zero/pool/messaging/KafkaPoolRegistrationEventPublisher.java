package com.zero.pool.messaging;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.KafkaEventPublisher;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetRegisteredData;
import com.zero.common.domain.events.bets.BetRejectedData;
import com.zero.common.domain.events.bets.BetRejectedReason;
import com.zero.common.domain.events.pool.PoolRegisterAcceptedData;
import com.zero.common.domain.events.pool.PoolRegisterRejectedData;
import com.zero.common.domain.events.pool.PoolTotalsUpdatedData;
import com.zero.common.domain.SelectionIndexResolver;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Publishes pool registration outcomes and aggregate totals.
 */
@Component
class KafkaPoolRegistrationEventPublisher {

    private static final String EVENT_SOURCE = "pool-service";
    private static final String EVENT_VERSION = "v1";
    private static final String SCHEMA_BASE = "https://schemas.zero-project.io/";
    private static final String SCHEMA_POOL_REGISTER_ACCEPTED = SCHEMA_BASE + "pool.register.accepted.v1.json";
    private static final String SCHEMA_POOL_REGISTER_REJECTED = SCHEMA_BASE + "pool.register.rejected.v1.json";
    private static final String SCHEMA_POOL_TOTALS_UPDATED = SCHEMA_BASE + "pool.totals.updated.v1.json";
    private static final String SCHEMA_BET_REGISTERED = SCHEMA_BASE + "betting.bet.registered.v1.json";
    private static final String SCHEMA_BET_REJECTED = SCHEMA_BASE + "betting.bet.rejected.v1.json";

    private final KafkaEventPublisher publisher;

    KafkaPoolRegistrationEventPublisher(KafkaEventPublisher publisher) {
        this.publisher = publisher;
    }

    void publishAccepted(PoolRegistrationRequestedContext context,
                         PoolRegistrationStateStore.PoolUpdateResult result) {
        PoolRegistrationStateStore.PoolAggregate aggregate = result.aggregate();
        BigDecimal gross = aggregate.grossPool();
        BigDecimal net = aggregate.netPool();

        int selectionIndex = resolveSelectionIndex(context.command());
        BetPoolType poolType = aggregate.product() != null ? aggregate.product() : context.command().product();

        PoolRegisterAcceptedData accepted = new PoolRegisterAcceptedData(
                context.command().betId(),
                context.command().ticketId(),
                context.command().poolId(),
                poolType != null ? poolType.name() : "UNKNOWN",
                context.command().accountId(),
                aggregate.currency(),
                selectionIndex,
                context.command().totalStake(),
                gross,
                net,
                context.command().requestedAt(),
                aggregate.topSelections(5).stream()
                        .map(stake -> new PoolRegisterAcceptedData.SelectionStake(stake.selectionKey(), stake.totalStake()))
                        .collect(Collectors.toList())
        );

        EventEnvelope.Builder<PoolRegisterAcceptedData> acceptedBuilder = EventEnvelope.<PoolRegisterAcceptedData>builder(
                        UUID.randomUUID().toString(),
                        "pool.register.accepted.v1",
                        EVENT_VERSION,
                        context.command().requestedAt(),
                        EVENT_SOURCE,
                        accepted)
                .correlationId(context.command().betId())
                .causationId(context.command().ticketId())
                .partitionKey(context.command().poolId())
                .schemaRef(SCHEMA_POOL_REGISTER_ACCEPTED)
                .schemaVersion("1")
                .producedAt(context.currentTime());
        if (context.command().channel() != null) {
            acceptedBuilder.addMetadata("channel", context.command().channel());
        }
        EventEnvelope<PoolRegisterAcceptedData> acceptedEnvelope = acceptedBuilder.build();
        publisher.publish(KafkaTopics.POOL_EVENTS, acceptedEnvelope);

        BetRegisteredData betRegistered = new BetRegisteredData(
                context.command().betId(),
                context.command().ticketId(),
                context.command().poolId(),
                context.command().accountId(),
                context.command().totalStake(),
                selectionIndex,
                gross,
                result.selectionTotal() == null ? BigDecimal.ZERO : result.selectionTotal().setScale(2, RoundingMode.HALF_UP),
                aggregate.currency(),
                context.command().requestedAt()
        );
        EventEnvelope<BetRegisteredData> registeredEnvelope = EventEnvelope.<BetRegisteredData>builder(
                        UUID.randomUUID().toString(),
                        "betting.bet.registered.v1",
                        EVENT_VERSION,
                        context.command().requestedAt(),
                        EVENT_SOURCE,
                        betRegistered)
                .correlationId(context.command().betId())
                .causationId(context.command().ticketId())
                .partitionKey(context.command().betId())
                .schemaRef(SCHEMA_BET_REGISTERED)
                .schemaVersion("1")
                .producedAt(context.currentTime())
                .build();
        publisher.publish(KafkaTopics.BET_REGISTERED_EVENTS, registeredEnvelope);

        PoolTotalsUpdatedData totals = new PoolTotalsUpdatedData(
                aggregate.poolId(),
                poolType != null ? poolType.name() : "UNKNOWN",
                gross,
                net,
                aggregate.selectionTotals().entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                entry -> entry.getValue().setScale(2, RoundingMode.HALF_UP),
                                (left, right) -> right,
                                LinkedHashMap::new
                        )),
                aggregate.currency(),
                aggregate.updatedAt()
        );

        EventEnvelope.Builder<PoolTotalsUpdatedData> totalsBuilder = EventEnvelope.<PoolTotalsUpdatedData>builder(
                        UUID.randomUUID().toString(),
                        "pool.totals.updated.v1",
                        EVENT_VERSION,
                        aggregate.updatedAt(),
                        EVENT_SOURCE,
                        totals)
                .correlationId(context.command().betId())
                .causationId(context.command().ticketId())
                .partitionKey(aggregate.poolId())
                .schemaRef(SCHEMA_POOL_TOTALS_UPDATED)
                .schemaVersion("1")
                .producedAt(context.currentTime());
        if (aggregate.currency() != null) {
            totalsBuilder.addMetadata("currency", aggregate.currency());
        }
        EventEnvelope<PoolTotalsUpdatedData> totalsEnvelope = totalsBuilder.build();
        publisher.publish(KafkaTopics.POOL_TOTALS, totalsEnvelope);
    }

    void publishRejected(PoolRegistrationRequestedContext context,
                         String reason,
                         String description) {
        PoolRegisterRejectedData payload = new PoolRegisterRejectedData(
                context.command().betId(),
                context.command().ticketId(),
                context.command().poolId(),
                reason,
                description,
                context.currentTime()
        );

        EventEnvelope.Builder<PoolRegisterRejectedData> rejectedBuilder = EventEnvelope.<PoolRegisterRejectedData>builder(
                        UUID.randomUUID().toString(),
                        "pool.register.rejected.v1",
                        EVENT_VERSION,
                        context.currentTime(),
                        EVENT_SOURCE,
                        payload)
                .correlationId(context.command().betId())
                .causationId(context.command().ticketId())
                .partitionKey(context.command().poolId())
                .schemaRef(SCHEMA_POOL_REGISTER_REJECTED)
                .schemaVersion("1")
                .producedAt(context.currentTime());
        if (reason != null) {
            rejectedBuilder.addMetadata("reason", reason);
        }
        EventEnvelope<PoolRegisterRejectedData> envelope = rejectedBuilder.build();
        publisher.publish(KafkaTopics.POOL_EVENTS, envelope);

        BetRejectedData rejected = new BetRejectedData(
                context.command().betId(),
                context.command().ticketId(),
                context.command().accountId(),
                context.command().poolId(),
                mapReason(reason),
                description,
                context.currentTime()
        );
        EventEnvelope.Builder<BetRejectedData> betRejectedBuilder = EventEnvelope.<BetRejectedData>builder(
                        UUID.randomUUID().toString(),
                        "betting.bet.rejected.v1",
                        EVENT_VERSION,
                        context.currentTime(),
                        EVENT_SOURCE,
                        rejected)
                .correlationId(context.command().betId())
                .causationId(context.command().ticketId())
                .partitionKey(context.command().betId())
                .schemaRef(SCHEMA_BET_REJECTED)
                .schemaVersion("1")
                .producedAt(context.currentTime());
        if (reason != null) {
            betRejectedBuilder.addMetadata("reason", reason);
        }
        EventEnvelope<BetRejectedData> betRejectedEnvelope = betRejectedBuilder.build();
        publisher.publish(KafkaTopics.BET_EVENTS, betRejectedEnvelope);
    }

    private int resolveSelectionIndex(PoolRegistrationRequestedData command) {
        if (command.selections() == null || command.selections().isEmpty()) {
            return 0;
        }
        return SelectionIndexResolver.resolve(command.selections().get(0)).orElse(0);
    }

    private BetRejectedReason mapReason(String reasonCode) {
        if (reasonCode == null) {
            return BetRejectedReason.SYSTEM_ERROR;
        }
        return switch (reasonCode) {
            case "POOL_NOT_OPEN", "POOL_CLOSED" -> BetRejectedReason.POOL_CLOSED;
            case "INVALID_SELECTION" -> BetRejectedReason.INVALID_SELECTION;
            case "INSUFFICIENT_FUNDS" -> BetRejectedReason.INSUFFICIENT_FUNDS;
            case "LIMIT_EXCEEDED" -> BetRejectedReason.LIMIT_EXCEEDED;
            default -> BetRejectedReason.SYSTEM_ERROR;
        };
    }
}
