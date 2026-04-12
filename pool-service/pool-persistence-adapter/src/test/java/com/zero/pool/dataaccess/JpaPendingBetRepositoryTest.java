package com.zero.pool.dataaccess;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.bets.BetPlacedData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import(JpaPendingBetRepository.class)
class JpaPendingBetRepositoryTest {

    @Autowired
    private JpaPendingBetRepository repository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @Test
    void savesFindsAndDeletesPendingBet() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                Map.of("runner", "1")
        );
        BetPlacedData betPlaced = new BetPlacedData(
                "tkt-1",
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

        repository.save(betPlaced);

        assertThat(repository.findByBetId("bet-1")).contains(betPlaced);

        repository.delete("bet-1");

        assertThat(repository.findByBetId("bet-1")).isEmpty();
    }

    @Test
    void doesNotOverwriteTerminalPendingBetStatusOnReplay() {
        BetSelection selection = new BetSelection(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(1L),
                1,
                Map.of("runner", "1")
        );
        BetPlacedData registered = new BetPlacedData(
                "tkt-2",
                "bet-2",
                "acct-1",
                "pool-1",
                selection,
                BigDecimal.TEN,
                "HKD",
                "ONLINE",
                "REGISTERED",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        repository.save(registered);

        BetPlacedData replayedPending = new BetPlacedData(
                "tkt-2",
                "bet-2",
                "acct-1",
                "pool-1",
                selection,
                BigDecimal.TEN,
                "HKD",
                "ONLINE",
                "PENDING",
                Instant.parse("2025-01-01T00:01:00Z")
        );
        repository.save(replayedPending);

        assertThat(repository.findByBetId("bet-2"))
                .map(BetPlacedData::status)
                .contains("REGISTERED");
    }
}
