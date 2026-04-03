package com.zero.wagering.domain.core;

import com.zero.common.domain.BetTypeRegistry;
import com.zero.common.domain.YamlBetTypeRegistry;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultBetPlacementServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void acceptsBetWhenStakeMatchesUnitStake() throws Exception {
        DefaultBetPlacementService service = new DefaultBetPlacementService(createRegistry(), FIXED_CLOCK);
        BetPlacementRequest request = requestWithStake(BigDecimal.valueOf(5), 1, BigDecimal.valueOf(5));

        BetPlacementResult result = service.placeTicket(request);

        assertThat(result.acceptedBets().size()).isEqualTo(1);
    }

    @Test
    void rejectsBetWhenBaseStakeNotAlignedToUnitStake() throws Exception {
        DefaultBetPlacementService service = new DefaultBetPlacementService(createRegistry(), FIXED_CLOCK);
        BetPlacementRequest request = requestWithStake(BigDecimal.valueOf(4), 1, BigDecimal.valueOf(4));

        BetPlacementResult result = service.placeTicket(request);

        assertThat(result.acceptedBets().size()).isEqualTo(0);
    }

    @Test
    void acceptsTierceSystemSelection() throws Exception {
        DefaultBetPlacementService service = new DefaultBetPlacementService(createRegistry(), FIXED_CLOCK);
        BetPlacementRequest request = requestWithStake(
                BetPoolType.TIERCE,
                SelectionFormat.SYSTEM,
                List.of(0x3L, 0xCL, 0x30L),
                BigDecimal.valueOf(2),
                1,
                BigDecimal.valueOf(2)
        );

        BetPlacementResult result = service.placeTicket(request);

        assertThat(result.acceptedBets().size()).isEqualTo(1);
    }

    @Test
    void generatesBetIdFromConfiguredGeneratorWhenMissing() throws Exception {
        DefaultBetPlacementService service =
                new DefaultBetPlacementService(createRegistry(), FIXED_CLOCK, () -> "ulid-generated-bet-id");
        BetPlacementRequest request = requestWithMissingBetId();

        BetPlacementResult result = service.placeTicket(request);

        assertThat(result.acceptedBets().size()).isEqualTo(1);
        assertThat(result.acceptedBets().getFirst().betId()).isEqualTo("ulid-generated-bet-id");
    }

    private static BetPlacementRequest requestWithStake(BigDecimal baseStake,
                                                        int combinations,
                                                        BigDecimal totalStake) {
        return requestWithStake(BetPoolType.WIN, SelectionFormat.SIMPLE, List.of(0x1L), baseStake, combinations, totalStake);
    }

    private static BetPlacementRequest requestWithStake(BetPoolType poolType,
                                                        SelectionFormat format,
                                                        List<Long> masks,
                                                        BigDecimal baseStake,
                                                        int combinations,
                                                        BigDecimal totalStake) {
        BetSelectionDescriptor selection = new BetSelectionDescriptor(
                poolType,
                format,
                masks,
                1,
                Map.of()
        );
        BetDescriptor descriptor = new BetDescriptor(
                "bet-1",
                "pool-1",
                BigDecimal.ONE,
                baseStake,
                combinations,
                totalStake,
                selection
        );
        return new BetPlacementRequest(
                "ticket-1",
                "req-1",
                "corr-1",
                "acct-1",
                "RETAIL",
                "HKD",
                List.of(descriptor)
        );
    }

    private static BetPlacementRequest requestWithMissingBetId() {
        BetSelectionDescriptor selection = new BetSelectionDescriptor(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
                1,
                Map.of()
        );
        BetDescriptor descriptor = new BetDescriptor(
                null,
                "pool-1",
                BigDecimal.ONE,
                BigDecimal.valueOf(5),
                1,
                BigDecimal.valueOf(5),
                selection
        );
        return new BetPlacementRequest(
                "ticket-1",
                "req-1",
                "corr-1",
                "acct-1",
                "RETAIL",
                "HKD",
                List.of(descriptor)
        );
    }

    private static BetTypeRegistry createRegistry() throws IOException {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();
        registry.load("/bet-rules.yaml");
        return registry;
    }
}
