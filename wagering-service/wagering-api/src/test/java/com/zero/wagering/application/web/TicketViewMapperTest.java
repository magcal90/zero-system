package com.zero.wagering.application.web;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.BetStatus;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.wagering.domain.application.service.TicketStatus;
import com.zero.wagering.domain.application.service.WageringTicket;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TicketViewMapperTest {

    @Test
    void derivesSelectionDisplayFromStoredMasks() {
        BetSelection selection = new BetSelection(
                BetPoolType.FORECAST,
                SelectionFormat.BOX,
                List.of(0b111L, 0b111L),
                null,
                Map.of()
        );
        Bet bet = new Bet(
                "bet-1",
                "acct-1",
                "pool-1",
                List.of(selection),
                BigDecimal.ONE,
                BigDecimal.TWO,
                3,
                BigDecimal.valueOf(6),
                BetStatus.ACCEPTED,
                Instant.parse("2025-01-01T00:00:00Z")
        );
        WageringTicket ticket = new WageringTicket(
                "ticket-1",
                "req-1",
                "corr-1",
                "acct-1",
                "ONLINE",
                "HKD",
                Instant.parse("2025-01-01T00:00:00Z"),
                TicketStatus.ACCEPTED,
                1,
                0,
                List.of(bet)
        );

        TicketViewDto view = TicketViewMapper.toView(ticket);

        assertThat(view.acceptedBets()).hasSize(1);
        assertThat(view.acceptedBets().getFirst().selectionDisplay()).isEqualTo("1-2-3");
    }
}
