package com.zero.pool.messaging;

import tools.jackson.databind.ObjectMapper;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.application.schema.EnvelopeValidator;
import com.zero.common.application.schema.PayloadValidator;
import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.pool.domain.application.service.PendingBetRepository;
import com.zero.pool.domain.application.service.PoolRegistrationCoordinator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class PoolRegistrationConsumerTest {

    private PendingBetRepository pendingBetRepository;
    private PoolRegistrationCoordinator coordinator;
    private PoolRegistrationConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        pendingBetRepository = mock(PendingBetRepository.class);
        coordinator = mock(PoolRegistrationCoordinator.class);
        objectMapper = JsonMapper.builder().findAndAddModules().build();
        PayloadValidator payloadValidator = new PayloadValidator() {
            @Override
            public <T> void validate(T payload) {
                // skip schema validation for unit test
            }
        };
        consumer = new PoolRegistrationConsumer(
                pendingBetRepository,
                coordinator,
                new JsonEventEnvelopeReader(objectMapper),
                new EnvelopeValidator(),
                payloadValidator
        );
    }

    @Test
    void invokesCoordinatorWithPendingBet() throws Exception {
        PoolRegistrationRequestedData command = sampleCommand("bet-1");
        BetPlacedData pending = new BetPlacedData(
                command.ticketId(),
                command.betId(),
                command.accountId(),
                command.poolId(),
                command.selections().getFirst(),
                command.totalStake(),
                command.currency(),
                command.channel(),
                "PENDING",
                command.requestedAt()
        );
        when(pendingBetRepository.findByBetId("bet-1")).thenReturn(Optional.of(pending));

        consumer.onMessage(envelope(command));

        verify(coordinator).completeRegistration(pending, "corr-bet-1");
    }

    @Test
    void buildsBetPlacedWhenPendingMissing() throws Exception {
        PoolRegistrationRequestedData command = sampleCommand("bet-2");
        when(pendingBetRepository.findByBetId("bet-2")).thenReturn(Optional.empty());

        consumer.onMessage(envelope(command));

        ArgumentCaptor<BetPlacedData> captor = ArgumentCaptor.forClass(BetPlacedData.class);
        verify(coordinator).completeRegistration(captor.capture(), eq("corr-bet-2"));
        BetPlacedData captured = captor.getValue();
        assertThat(captured.poolId()).isEqualTo(command.poolId());
        assertThat(captured.selection().poolType()).isEqualTo(BetPoolType.WIN);
        assertThat(captured.totalStake()).isEqualByComparingTo(command.totalStake());
        verifyNoMoreInteractions(coordinator);
    }

    private String envelope(PoolRegistrationRequestedData command) throws Exception {
        EventEnvelope<PoolRegistrationRequestedData> envelope = new EventEnvelope<>(
                "event-" + command.betId(),
                "pool.register.requested.v1",
                "v1",
                command.requestedAt(),
                "corr-" + command.betId(),
                "wagering-service",
                command
        );
        return objectMapper.writeValueAsString(envelope);
    }

    private PoolRegistrationRequestedData sampleCommand(String betId) {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                null
        );
        return new PoolRegistrationRequestedData(
                "ticket-1",
                betId,
                "acct-1",
                "pool-1",
                "race-1",
                BetPoolType.WIN,
                List.of(selection),
                BigDecimal.ONE,
                BigDecimal.ONE,
                1,
                BigDecimal.valueOf(5),
                "ONLINE",
                "HKD",
                Instant.parse("2025-01-01T00:00:00Z")
        );
    }
}
