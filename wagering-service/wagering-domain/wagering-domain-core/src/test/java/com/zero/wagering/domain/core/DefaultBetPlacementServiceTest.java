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

import static org.junit.jupiter.api.Assertions.assertEquals;

class DefaultBetPlacementServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2025-01-01T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void acceptsBetWhenStakeMatchesUnitStake() throws IOException {
        DefaultBetPlacementService service = new DefaultBetPlacementService(createRegistry(), FIXED_CLOCK);
        BetPlacementRequest request = requestWithStake(BigDecimal.valueOf(5), 1, BigDecimal.valueOf(5));

        BetPlacementResult result = service.placeTicket(request);

        assertEquals(1, result.acceptedBets().size());
    }

    @Test
    void rejectsBetWhenBaseStakeNotAlignedToUnitStake() throws IOException {
        DefaultBetPlacementService service = new DefaultBetPlacementService(createRegistry(), FIXED_CLOCK);
        BetPlacementRequest request = requestWithStake(BigDecimal.valueOf(4), 1, BigDecimal.valueOf(4));

        BetPlacementResult result = service.placeTicket(request);

        assertEquals(0, result.acceptedBets().size());
    }

    private static BetPlacementRequest requestWithStake(BigDecimal baseStake,
                                                        int combinations,
                                                        BigDecimal totalStake) {
        BetSelectionDescriptor selection = new BetSelectionDescriptor(
                BetPoolType.WIN,
                SelectionFormat.SIMPLE,
                List.of(0x1L),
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

    private static BetTypeRegistry createRegistry() throws IOException {
        YamlBetTypeRegistry registry = new YamlBetTypeRegistry();
        registry.load("/bet-rules.yaml");
        return registry;
    }
}
