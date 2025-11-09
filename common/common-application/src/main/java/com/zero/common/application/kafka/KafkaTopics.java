package com.zero.common.application.kafka;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Canonical topic identifiers centralised for reuse. Aligns with docs/design/data/kafka-topics-schema.md.
 */
public final class KafkaTopics {

    // Race lifecycle
    public static final String RACE_OPENED = "race.opened";
    public static final String RACE_CLOSED = "race.closed";
    public static final String RACE_RESULT = "race.result";

    // Pool lifecycle
    public static final String POOL_ACTIVATED = "pool.activated";
    public static final String POOL_CANCELLED = "pool.cancelled";
    public static final String POOL_TOTALS = "pool.totals";

    // Bet lifecycle
    public static final String BET_PLACED = "bet.placed";
    public static final String BET_REGISTERED = "bet.registered";
    public static final String BET_CANCELLED = "bet.cancelled";
    public static final String BET_SETTLED = "bet.settled";

    // Ticket lifecycle
    public static final String TICKET_ISSUED = "wagering.ticket-issued.v1";
    public static final String TICKET_UPDATED = "wagering.ticket.updated.v1";

    // Wallet + accounting
    public static final String WALLET_DEBIT_REQUESTED = "wallet.debit.requested";
    public static final String WALLET_DEBIT_COMPLETED = "wallet.debit.completed";
    public static final String WALLET_CREDIT_REQUESTED = "wallet.credit.requested";
    public static final String WALLET_CREDIT_COMPLETED = "wallet.credit.completed";
    public static final String TRANSACTION_CREATED = "transaction.created";

    // Settlement & reporting
    public static final String RECONCILE_REPORT = "reconcile.report";
    public static final String LEG_SETTLED = "leg.settled";

    // Workflow/orchestration
    public static final String ROLLBET_CONTINUED = "rollbet.continued";
    public static final String WORKFLOW_COMPLETED = "workflow.completed";

    // Aggregated domains (legacy compatibility)
    public static final String RACE_EVENTS = "race.events";
    public static final String BET_EVENTS = "bet.events";
    public static final String BET_REGISTERED_EVENTS = "bet.registered";
    public static final String POOL_EVENTS = "pool.events";
    public static final String DIVIDEND_EVENTS = "dividend.events";
    public static final String SETTLEMENT_EVENTS = "settlement.events";
    public static final String WALLET_EVENTS = "wallet.events";
    public static final String NOTIFICATION_EVENTS = "notification.events";
    public static final String TICKET_EVENTS = "ticket.events";

    // DLQ
    public static final String WALLET_COMMAND_DLQ = "wallet.cmd.dlq";

    private static final Set<String> ALL_TOPICS;

    static {
        LinkedHashSet<String> topics = new LinkedHashSet<>();
        topics.add(RACE_OPENED);
        topics.add(RACE_CLOSED);
        topics.add(RACE_RESULT);
        topics.add(POOL_ACTIVATED);
        topics.add(POOL_CANCELLED);
        topics.add(POOL_TOTALS);
        topics.add(BET_PLACED);
        topics.add(BET_REGISTERED);
        topics.add(BET_CANCELLED);
        topics.add(BET_SETTLED);
        topics.add(TICKET_ISSUED);
        topics.add(TICKET_UPDATED);
        topics.add(WALLET_DEBIT_REQUESTED);
        topics.add(WALLET_DEBIT_COMPLETED);
        topics.add(WALLET_CREDIT_REQUESTED);
        topics.add(WALLET_CREDIT_COMPLETED);
        topics.add(TRANSACTION_CREATED);
        topics.add(RECONCILE_REPORT);
        topics.add(LEG_SETTLED);
        topics.add(ROLLBET_CONTINUED);
        topics.add(WORKFLOW_COMPLETED);
        topics.add(RACE_EVENTS);
        topics.add(BET_EVENTS);
        topics.add(BET_REGISTERED_EVENTS);
        topics.add(POOL_EVENTS);
        topics.add(DIVIDEND_EVENTS);
        topics.add(SETTLEMENT_EVENTS);
        topics.add(WALLET_EVENTS);
        topics.add(NOTIFICATION_EVENTS);
        topics.add(TICKET_EVENTS);
        topics.add(WALLET_COMMAND_DLQ);
        ALL_TOPICS = Collections.unmodifiableSet(topics);
    }

    private KafkaTopics() {
    }

    /**
     * Returns {@code true} when the topic name matches one of the canonical entries.
     */
    public static boolean isKnownTopic(String topicName) {
        return topicName != null && ALL_TOPICS.contains(topicName);
    }

    /**
     * Exposes an immutable view of all registered topics for tooling (e.g., auto-subscription).
     */
    public static Set<String> all() {
        return ALL_TOPICS;
    }
}
