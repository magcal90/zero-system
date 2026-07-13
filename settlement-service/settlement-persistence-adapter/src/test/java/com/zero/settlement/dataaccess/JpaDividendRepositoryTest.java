package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.DividendRepository;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;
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
@Import(JpaDividendRepository.class)
class JpaDividendRepositoryTest {

    @Autowired
    private DividendRepository repository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @Test
    void persistsAndLoadsDeclaredDividendsByRaceInDeclarationOrder() {
        repository.save(record("dividend-2", "pool-2", "2025-01-01T00:02:00Z", Map.of(),
                new BigDecimal("123.45"), true, "CARRY_FORWARD"));
        repository.save(record("dividend-1", "pool-1", "2025-01-01T00:01:00Z", Map.of(1, new BigDecimal("8.00")),
                BigDecimal.ZERO, false, "PAYABLE"));

        List<DividendRecord> records = repository.findByRaceId("race-1");

        assertThat(records).extracting(DividendRecord::dividendId)
                .containsExactly("dividend-1", "dividend-2");
        assertThat(records.getFirst().dividends()).containsEntry(1, new BigDecimal("8.00"));
        assertThat(records.getFirst().currency()).isEqualTo("HKD");
        assertThat(records.getFirst().poolOutcome()).isEqualTo("PAYABLE");
        assertThat(records.getFirst().resultRows()).extracting(DividendDeclarationLine::status)
                .containsExactly("PAYABLE", "UNBACKED");
        assertThat(records.get(1).carryForwardAmount()).isEqualByComparingTo("123.45");
        assertThat(records.get(1).poolOutcome()).isEqualTo("CARRY_FORWARD");
        assertThat(records.get(1).poolType()).isEqualTo("TIERCE");
    }

    private DividendRecord record(String dividendId,
                                  String poolId,
                                  String declaredAt,
                                  Map<Integer, BigDecimal> dividends,
                                  BigDecimal carryForwardAmount,
                                  boolean carryForward,
                                  String poolOutcome) {
        return new DividendRecord(
                dividendId,
                poolId,
                "race-1",
                Instant.parse(declaredAt),
                dividends,
                "RULE-1",
                "WHOLE_DOLLAR_DOWN",
                "HKD",
                carryForwardAmount,
                carryForward,
                resultRows(poolOutcome),
                poolOutcome,
                carryForward ? "TIERCE" : "WIN"
        );
    }

    private List<DividendDeclarationLine> resultRows(String poolOutcome) {
        if ("CARRY_FORWARD".equals(poolOutcome)) {
            return List.of(new DividendDeclarationLine(
                    "TCE:1-2-3",
                    BigDecimal.ONE,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    "UNBACKED"
            ));
        }
        return List.of(
                new DividendDeclarationLine(
                        "WIN:1",
                        new BigDecimal("1.00000000"),
                        new BigDecimal("1.00000000"),
                        new BigDecimal("10.00"),
                        new BigDecimal("8.00000000"),
                        new BigDecimal("8.00"),
                        new BigDecimal("80.00"),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        "PAYABLE"
                ),
                new DividendDeclarationLine(
                        "WIN:2",
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        "UNBACKED"
                )
        );
    }
}
