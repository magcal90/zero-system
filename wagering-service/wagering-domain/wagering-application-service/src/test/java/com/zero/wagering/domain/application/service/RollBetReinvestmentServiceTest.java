package com.zero.wagering.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.BetPlacedData;
import com.zero.common.domain.events.bets.BetPlacementRequestedData;
import com.zero.common.domain.events.bets.PoolRegistrationRequestedData;
import com.zero.common.domain.events.ticket.TicketIssuedData;
import com.zero.common.domain.events.ticket.TicketUpdatedData;
import com.zero.common.domain.events.wallet.WalletDebitRequestedData;
import com.zero.common.domain.events.wallet.WalletRefundRequestedData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RollBetReinvestmentServiceTest {

    @Test
    void publishesDeterministicEventIdsForSameRollBetLeg() {
        CapturingGateway gateway = new CapturingGateway();
        RollBetReinvestmentService service = new RollBetReinvestmentService(
                gateway,
                Clock.fixed(Instant.parse("2026-03-26T00:00:00Z"), ZoneOffset.UTC)
        );
        RollBetContinuationCommand command = new RollBetContinuationCommand(
                "roll-abc",
                2,
                3,
                "pool-2",
                "acct-1",
                "WEB",
                "HKD",
                "SIMPLE",
                List.of(1L, 4L),
                1,
                BigDecimal.TEN
        );

        service.continueRollBet(command);
        String firstBetPlacedEventId = gateway.lastBetPlaced.eventId();
        String firstPoolRequestEventId = gateway.lastPoolRequest.eventId();

        service.continueRollBet(command);

        assertThat(gateway.lastBetPlaced.eventId()).isEqualTo(firstBetPlacedEventId);
        assertThat(gateway.lastPoolRequest.eventId()).isEqualTo(firstPoolRequestEventId);
    }

    @Test
    void rejectsNonPositiveStakeForReinvestmentCommand() {
        assertThatThrownBy(() -> new RollBetContinuationCommand(
                "roll-xyz",
                2,
                3,
                "pool-2",
                "acct-1",
                "WEB",
                "HKD",
                "SIMPLE",
                List.of(1L),
                1,
                BigDecimal.ZERO
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("stakeAmount must be > 0");
    }

    @Test
    void rejectsWhenToLegExceedsTotalLegs() {
        assertThatThrownBy(() -> new RollBetContinuationCommand(
                "roll-xyz",
                4,
                3,
                "pool-2",
                "acct-1",
                "WEB",
                "HKD",
                "SIMPLE",
                List.of(1L),
                1,
                BigDecimal.ONE
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("toLeg must be <= totalLegs");
    }

    private static final class CapturingGateway implements WageringEventGateway {
        private EventEnvelope<BetPlacedData> lastBetPlaced;
        private EventEnvelope<PoolRegistrationRequestedData> lastPoolRequest;

        @Override
        public void publishBetRequested(EventEnvelope<BetPlacementRequestedData> envelope) {
        }

        @Override
        public void publishBetPlaced(EventEnvelope<BetPlacedData> envelope) {
            this.lastBetPlaced = envelope;
        }

        @Override
        public void publishRollBetPlaced(EventEnvelope<Map<String, Object>> envelope) {
        }

        @Override
        public void publishPoolRegistrationRequested(EventEnvelope<PoolRegistrationRequestedData> envelope) {
            this.lastPoolRequest = envelope;
        }

        @Override
        public void publishWalletDebitRequested(EventEnvelope<WalletDebitRequestedData> envelope) {
        }

        @Override
        public void publishWalletRefundRequested(EventEnvelope<WalletRefundRequestedData> envelope) {
        }

        @Override
        public void publishTicketIssued(EventEnvelope<TicketIssuedData> envelope) {
        }

        @Override
        public void publishTicketUpdated(EventEnvelope<TicketUpdatedData> envelope) {
        }
    }
}

