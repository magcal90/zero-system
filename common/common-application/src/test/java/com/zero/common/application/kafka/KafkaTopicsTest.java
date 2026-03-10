package com.zero.common.application.kafka;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KafkaTopicsTest {

    @Test
    void settlementCommandTopicIsRegistered() {
        assertEquals("zero.settlement.cmd.v1", KafkaTopics.SETTLEMENT_COMMANDS);
        assertTrue(KafkaTopics.isKnownTopic(KafkaTopics.SETTLEMENT_COMMANDS));
        assertTrue(KafkaTopics.all().contains(KafkaTopics.SETTLEMENT_COMMANDS));
    }

    @Test
    void walletCommandTopicRemainsCanonical() {
        assertEquals("zero.wallet.cmd.v1", KafkaTopics.WALLET_COMMANDS);
        assertTrue(KafkaTopics.isKnownTopic(KafkaTopics.WALLET_COMMANDS));
    }
}
