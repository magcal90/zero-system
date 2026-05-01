package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.core.BetSettlementOutcome;
import com.zero.settlement.domain.core.SettlementBet;
import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.common.domain.events.bets.BetSettlementStatus;
import com.zero.settlement.domain.application.service.SettlementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Testcontainers(disabledWithoutDocker = true)
@Import(JpaSettlementRepository.class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class JpaSettlementRepositoryTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("settlement_service")
            .withUsername("settlement_user")
            .withPassword("settlement_pass");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "update");
    }

    @Autowired
    private SettlementRepository repository;

    @Autowired
    private BetSettlementJpaRepository betSettlementRepository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @Test
    void savesAndSettlesBets() {
        SettlementBet bet = new SettlementBet(
                "bet-1",
                "ticket-1",
                "acct-1",
                "corr-1",
                "pool-1",
                1,
                "WIN:1",
                new BigDecimal("10.00"),
                "HKD",
                "WALLET_ACCOUNT",
                "RECTIFIABLE",
                false,
                null,
                null
        );
        repository.saveBet(bet);

        List<SettlementBet> loaded = repository.findBetsByPoolId("pool-1");
        assertThat(loaded).hasSize(1);
        assertThat(loaded.getFirst().selectionKey()).isEqualTo("WIN:1");
        assertThat(loaded.getFirst().selectionRef())
                .isEqualTo(new CanonicalSelectionRef(1L, 0L, 0L, 0L, false));

        BetSettlementOutcome outcome = new BetSettlementOutcome(
                "bet-1",
                BetSettlementStatus.WON,
                new BigDecimal("123.00"),
                BigDecimal.ZERO,
                Instant.parse("2025-01-01T00:05:00Z")
        );

        repository.recordSettlement(
                "settlement-1",
                "pool-1",
                "race-1",
                loaded,
                List.of(outcome),
                new BigDecimal("123.00"),
                "HKD",
                Instant.parse("2025-01-01T00:05:00Z"),
                1,
                1,
                0
        );

        assertThat(repository.findBetsByPoolId("pool-1")).isEmpty();
        List<BetSettlementEntity> stored = betSettlementRepository.findByPoolIdAndDividendVersionOrderByBetIdAsc("pool-1", 1);
        assertThat(stored).hasSize(1);
        BetSettlementEntity first = stored.getFirst();
        assertThat(first.getTicketId()).isEqualTo("ticket-1");
        assertThat(first.getAccountId()).isEqualTo("acct-1");
        assertThat(first.getCorrelationId()).isEqualTo("corr-1");
        assertThat(first.getRaceId()).isEqualTo("race-1");
        assertThat(first.getSelectionIndex()).isEqualTo(1);
        assertThat(first.getSelectionKey()).isEqualTo("WIN:1");
        assertThat(first.getSelectionMask1()).isEqualTo(1L);
        assertThat(first.getSelectionMask2()).isZero();
        assertThat(first.getStake()).isEqualByComparingTo("10.00");
        assertThat(first.getResultVersion()).isEqualTo(1);
        assertThat(first.getDividendVersion()).isEqualTo(1);
        assertThat(first.getPreviousDividendVersion()).isZero();
        assertThat(first.getPayoutChannel()).isEqualTo("WALLET_ACCOUNT");
        assertThat(first.getBettorFinality()).isEqualTo("RECTIFIABLE");
        assertThat(betSettlementRepository.findTopByCorrelationIdOrderBySettledAtDesc("corr-1"))
                .isPresent()
                .get()
                .extracting(BetSettlementEntity::getBetId)
                .isEqualTo("bet-1");
    }

    @Test
    void returnsEmptyWhenNoPendingBetsForPool() {
        assertThat(repository.findBetsByPoolId("missing-pool")).isEmpty();
    }
}
