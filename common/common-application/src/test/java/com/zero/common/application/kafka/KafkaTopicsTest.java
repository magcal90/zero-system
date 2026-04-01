package com.zero.common.application.kafka;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaTopicsTest {

    @Test
    void settlementCommandTopicIsRegistered() {
        assertThat(KafkaTopics.SETTLEMENT_COMMANDS).isEqualTo("zero.settlement.cmd.v1");
        assertThat(KafkaTopics.isKnownTopic(KafkaTopics.SETTLEMENT_COMMANDS)).isTrue();
        assertThat(KafkaTopics.all().contains(KafkaTopics.SETTLEMENT_COMMANDS)).isTrue();
    }

    @Test
    void walletCommandTopicRemainsCanonical() {
        assertThat(KafkaTopics.WALLET_COMMANDS).isEqualTo("zero.wallet.cmd.v1");
        assertThat(KafkaTopics.isKnownTopic(KafkaTopics.WALLET_COMMANDS)).isTrue();
    }
}
