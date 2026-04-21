package com.zero.wagering.dataaccess;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.Bet;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.BetStatus;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.wagering.domain.application.service.TicketStatus;
import com.zero.wagering.domain.application.service.WageringTicket;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({JpaTicketRepository.class, JpaTicketRepositoryTest.Config.class})
class JpaTicketRepositoryTest {

    @Autowired
    private JpaTicketRepository repository;

    @Test
    void savesAndLoadsTicket() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                null,
                Map.of()
        );
        Bet bet = new Bet(
                "bet-1",
                "acct-1",
                "pool-1",
                List.of(selection),
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                BetStatus.ACCEPTED,
                Instant.parse("2025-01-01T00:00:00Z")
        );

        WageringTicket ticket = new WageringTicket(
                "ticket-1",
                "req-1",
                "corr-1",
                "acct-1",
                "RETAIL_TERMINAL",
                "HKD",
                Instant.parse("2025-01-01T00:00:00Z"),
                TicketStatus.ACCEPTED,
                1,
                0,
                List.of(bet)
        );

        repository.save(ticket);

        WageringTicket loaded = repository.findByTicketId("ticket-1").orElseThrow();
        assertThat(loaded.ticketId()).isEqualTo("ticket-1");
        assertThat(loaded.acceptedBets()).hasSize(1);
        assertThat(loaded.acceptedBets().get(0).betId()).isEqualTo("bet-1");
        assertThat(repository.findByRequestId("missing-request")).isEmpty();
    }
    @org.springframework.boot.SpringBootConfiguration
    @org.springframework.boot.autoconfigure.EnableAutoConfiguration
    @org.springframework.boot.persistence.autoconfigure.EntityScan(basePackageClasses = TicketEntity.class)
    static class Config {
    }
}
