package com.zero.pool.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zero.common.application.messaging.ProtobufEnvelopeMapper;
import com.zero.common.application.messaging.ProtobufEventMapper;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import com.zero.pool.domain.application.service.PendingBetRepository;
import com.zero.pool.domain.application.service.PoolRegistrationCoordinator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;

class WalletDebitedConsumerTest {

    private PendingBetRepository pendingBetRepository;
    private PoolRegistrationCoordinator coordinator;
    private WalletDebitedConsumer consumer;
    private ProtobufEnvelopeMapper envelopeMapper;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        pendingBetRepository = mock(PendingBetRepository.class);
        coordinator = mock(PoolRegistrationCoordinator.class);
        envelopeMapper = new ProtobufEnvelopeMapper(new ProtobufEventMapper());
        objectMapper = new ObjectMapper().findAndRegisterModules();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // no-op for unit test
            }
        };
        consumer = new WalletDebitedConsumer(
                pendingBetRepository,
                coordinator,
                envelopeMapper,
                objectMapper,
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void completesRegistrationWhenWalletDebitedViaProto() {
        BetPlacedData pendingBet = samplePendingBet();
        when(pendingBetRepository.findByBetId("bet-1")).thenReturn(Optional.of(pendingBet));

        WalletDebitedData payload = sampleWalletDebited();
        EventEnvelope<WalletDebitedData> envelope = new EventEnvelope<>(
                "event-1",
                "account.wallet.debited.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:06Z"),
                "corr-1",
                "wallet-service",
                payload
        );

        consumer.onMessage(envelopeMapper.toProto(envelope).toByteArray());

        assertCompletedRegistration(pendingBet, payload);
    }

    @Test
    void completesRegistrationWhenWalletDebitedViaConnectJson() throws Exception {
        BetPlacedData pendingBet = samplePendingBet();
        when(pendingBetRepository.findByBetId("bet-1")).thenReturn(Optional.of(pendingBet));

        WalletDebitedData payload = sampleWalletDebited();
        consumer.onMessage(walletDebitedOutboxPayload(payload, Instant.parse("2025-01-01T00:00:06Z"), "corr-1"));

        assertCompletedRegistration(pendingBet, payload);
    }

    @Test
    void fallsBackToTicketLookupWhenWalletReferenceCarriesTicketId() {
        BetPlacedData pendingBet = samplePendingBet();
        WalletDebitedData payload = new WalletDebitedData(
                "acct-1",
                "acct-1",
                "txn-1",
                BigDecimal.TEN,
                BigDecimal.valueOf(90),
                "HKD",
                "ticket-1",
                Instant.parse("2025-01-01T00:00:05Z")
        );
        EventEnvelope<WalletDebitedData> envelope = new EventEnvelope<>(
                "event-2",
                "account.wallet.debited.v1",
                "v1",
                Instant.parse("2025-01-01T00:00:06Z"),
                "corr-1",
                "wallet-service",
                payload
        );
        when(pendingBetRepository.findByBetId("ticket-1")).thenReturn(Optional.empty());
        when(pendingBetRepository.findByTicketId("ticket-1")).thenReturn(Optional.of(pendingBet));

        consumer.onMessage(envelopeMapper.toProto(envelope).toByteArray());

        assertCompletedRegistration(pendingBet, payload);
    }

    private BetPlacedData samplePendingBet() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                null
        );
        return new BetPlacedData(
                "ticket-1",
                "bet-1",
                "acct-1",
                "pool-1",
                selection,
                BigDecimal.TEN,
                "HKD",
                "ONLINE",
                "PENDING",
                Instant.parse("2025-01-01T00:00:00Z")
        );
    }

    private WalletDebitedData sampleWalletDebited() {
        return new WalletDebitedData(
                "acct-1",
                "acct-1",
                "txn-1",
                BigDecimal.TEN,
                BigDecimal.valueOf(90),
                "HKD",
                "bet-1",
                Instant.parse("2025-01-01T00:00:05Z")
        );
    }

    private byte[] walletDebitedOutboxPayload(WalletDebitedData payload, Instant occurredAt, String correlationId) throws Exception {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("eventType", "account.wallet.debited.v1");
        root.put("eventVersion", "v1");
        root.put("occurredAt", occurredAt.toString());
        root.put("source", "wallet-service");
        root.set("payload", objectMapper.valueToTree(payload));
        root.put("correlationId", correlationId);
        root.put("producedAt", occurredAt.toString());
        root.put("partitionKey", correlationId);

        ObjectNode connectEnvelope = objectMapper.createObjectNode();
        connectEnvelope.set("schema", objectMapper.createObjectNode());
        connectEnvelope.set("payload", root);
        return objectMapper.writeValueAsBytes(connectEnvelope);
    }

    private void assertCompletedRegistration(BetPlacedData pendingBet, WalletDebitedData expectedPayload) {
        ArgumentCaptor<WalletDebitedData> captor = ArgumentCaptor.forClass(WalletDebitedData.class);
        verify(coordinator).completeRegistration(org.mockito.ArgumentMatchers.eq(pendingBet), captor.capture());
        WalletDebitedData actual = captor.getValue();
        assertThat(actual.walletId()).isEqualTo(expectedPayload.walletId());
        assertThat(actual.accountId()).isEqualTo(expectedPayload.accountId());
        assertThat(actual.transactionId()).isEqualTo(expectedPayload.transactionId());
        assertThat(actual.amount()).isEqualByComparingTo(expectedPayload.amount());
        assertThat(actual.balanceAfter()).isEqualByComparingTo(expectedPayload.balanceAfter());
        assertThat(actual.currency()).isEqualTo(expectedPayload.currency());
        assertThat(actual.referenceId()).isEqualTo(expectedPayload.referenceId());
        assertThat(actual.debitedAt()).isEqualTo(expectedPayload.debitedAt());
    }
}
