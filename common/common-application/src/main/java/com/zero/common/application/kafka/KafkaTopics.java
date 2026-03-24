package com.zero.common.application.kafka;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Canonical topic identifiers centralised for reuse. Aligns with ADR-010 topic strategy:
 * {@code zero.<service>.<type>.<vN>} where type ∈ {cmd, evt, pub}.
 */
public final class KafkaTopics {

    // Wagering
    public static final String WAGERING_COMMANDS = "zero.wagering.cmd.v1";
    public static final String WAGERING_EVENTS = "zero.wagering.evt.v1";
    public static final String WAGERING_PUBLIC = "zero.wagering.pub.v1";

    // Pool
    public static final String POOL_COMMANDS = "zero.pool.cmd.v1";
    public static final String POOL_EVENTS = "zero.pool.evt.v1";
    public static final String POOL_PUBLIC = "zero.pool.pub.v1";

    // Wallet
    public static final String WALLET_COMMANDS = "zero.wallet.cmd.v1";
    public static final String WALLET_EVENTS = "zero.wallet.evt.v1";
    public static final String WALLET_PUBLIC = "zero.wallet.pub.v1";

    // Ticketing (read models / downstream consumers)
    public static final String TICKET_EVENTS = "zero.ticket.evt.v1";

    // Event (race lifecycle)
    public static final String EVENT_EVENTS = "zero.event.evt.v1";

    // Settlement & Dividend domains
    public static final String SETTLEMENT_COMMANDS = "zero.settlement.cmd.v1";
    public static final String SETTLEMENT_EVENTS = "zero.settlement.evt.v1";
    public static final String DIVIDEND_EVENTS = "zero.dividend.evt.v1";

    // Notification & Orchestrator
    public static final String NOTIFICATION_EVENTS = "zero.notification.evt.v1";
    public static final String ORCHESTRATOR_EVENTS = "zero.orchestrator.evt.v1";

    // DLQ
    public static final String WALLET_COMMAND_DLQ = "zero.wallet.cmd.dlq.v1";
    public static final String ORCHESTRATOR_EVENT_DLQ = "zero.orchestrator.evt.dlq.v1";

    private static final Set<String> ALL_TOPICS;

    static {
        LinkedHashSet<String> topics = new LinkedHashSet<>();
        topics.add(WAGERING_COMMANDS);
        topics.add(WAGERING_EVENTS);
        topics.add(WAGERING_PUBLIC);
        topics.add(POOL_COMMANDS);
        topics.add(POOL_EVENTS);
        topics.add(POOL_PUBLIC);
        topics.add(WALLET_COMMANDS);
        topics.add(WALLET_EVENTS);
        topics.add(WALLET_PUBLIC);
        topics.add(TICKET_EVENTS);
        topics.add(EVENT_EVENTS);
        topics.add(SETTLEMENT_COMMANDS);
        topics.add(SETTLEMENT_EVENTS);
        topics.add(DIVIDEND_EVENTS);
        topics.add(NOTIFICATION_EVENTS);
        topics.add(ORCHESTRATOR_EVENTS);
        topics.add(WALLET_COMMAND_DLQ);
        topics.add(ORCHESTRATOR_EVENT_DLQ);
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
