package com.zero.common.application.kafka;

/**
 * Canonical topic identifiers centralised for reuse.
 */
public final class KafkaTopics {

    public static final String RACE_EVENTS = "race.events";
    public static final String BET_EVENTS = "bet.events";
    public static final String BET_REGISTERED_EVENTS = "bet.registered";
    public static final String POOL_EVENTS = "pool.events";
    public static final String DIVIDEND_EVENTS = "dividend.events";
    public static final String SETTLEMENT_EVENTS = "settlement.events";
    public static final String WALLET_EVENTS = "wallet.events";
    public static final String WALLET_COMMAND_DLQ = "wallet.cmd.dlq";
    public static final String NOTIFICATION_EVENTS = "notification.events";
    public static final String TICKET_EVENTS = "ticket.events";

    private KafkaTopics() {
    }
}
