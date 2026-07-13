package com.zero.settlement.application.web;

import com.zero.settlement.domain.application.service.DividendQueryService;
import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DividendQueryControllerTest {

    @Test
    void returnsDividendsByRace() throws Exception {
        DividendQueryService queryService = mock(DividendQueryService.class);
        when(queryService.getRaceDividendSnapshot("race-123")).thenReturn(
                new DividendQueryService.RaceDividendSnapshot(
                        "race-123",
                        Map.of("WIN", "2.05"),
                        List.of(new DividendQueryService.DeclaredDividendView(
                                "pool-win",
                                "race-123",
                                "WIN",
                                Instant.parse("2026-05-31T00:00:00Z"),
                                Map.of(1, new BigDecimal("2.05")),
                                "v1",
                                "DOWN",
                                "HKD",
                                BigDecimal.ZERO,
                                List.of(
                                        new DividendDeclarationLine(
                                                "WIN:1",
                                                new BigDecimal("1.00000000"),
                                                new BigDecimal("1.00000000"),
                                                new BigDecimal("10.00"),
                                                new BigDecimal("2.05000000"),
                                                new BigDecimal("2.05"),
                                                new BigDecimal("20.50"),
                                                BigDecimal.ZERO,
                                                BigDecimal.ZERO,
                                                "PAYABLE"
                                        ),
                                        new DividendDeclarationLine(
                                                "WIN:2",
                                                new BigDecimal("0.00000000"),
                                                BigDecimal.ZERO,
                                                BigDecimal.ZERO,
                                                BigDecimal.ZERO,
                                                BigDecimal.ZERO,
                                                BigDecimal.ZERO,
                                                BigDecimal.ZERO,
                                                BigDecimal.ZERO,
                                                "UNBACKED"
                                        )
                                ),
                                "PAYABLE",
                                null
                        ), new DividendQueryService.DeclaredDividendView(
                                "pool-tce",
                                "race-123",
                                "TCE",
                                Instant.parse("2026-05-31T00:01:00Z"),
                                Map.of(),
                                "v1",
                                "DOWN",
                                "HKD",
                                new BigDecimal("123.45"),
                                List.of(),
                                "CARRY_FORWARD",
                                instructionView("instruction-1",
                                        "pool-tce",
                                        "RESOLVED_NEXT_RACE_SAME_MEETING",
                                        "race-124",
                                        false)
                        ))
                )
        );
        when(queryService.findCarryForwardInstruction("pool-tce"))
                .thenReturn(Optional.of(instructionView("instruction-1",
                        "pool-tce",
                        "RESOLVED_NEXT_RACE_SAME_MEETING",
                        "race-124",
                        false)));
        when(queryService.findCarryForwardInstruction("missing")).thenReturn(Optional.empty());
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new DividendQueryController(queryService)).build();

        mockMvc.perform(get("/api/v1/dividends/races/{raceId}", "race-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raceId").value("race-123"))
                .andExpect(jsonPath("$.dividendsByType.WIN").value("2.05"))
                .andExpect(jsonPath("$.declarations[0].poolId").value("pool-win"))
                .andExpect(jsonPath("$.declarations[0].dividends.1").value(2.05))
                .andExpect(jsonPath("$.declarations[0].carryForwardAmount").value(0))
                .andExpect(jsonPath("$.declarations[0].poolOutcome").value("PAYABLE"))
                .andExpect(jsonPath("$.declarations[0].carryForwardInstruction").doesNotExist())
                .andExpect(jsonPath("$.declarations[0].resultRows[0].selectionKey").value("WIN:1"))
                .andExpect(jsonPath("$.declarations[0].resultRows[0].status").value("PAYABLE"))
                .andExpect(jsonPath("$.declarations[0].resultRows[1].selectionKey").value("WIN:2"))
                .andExpect(jsonPath("$.declarations[0].resultRows[1].status").value("UNBACKED"))
                .andExpect(jsonPath("$.declarations[0].resultRows[1].declaredDividend").value(0))
                .andExpect(jsonPath("$.declarations[1].poolId").value("pool-tce"))
                .andExpect(jsonPath("$.declarations[1].carryForwardAmount").value(123.45))
                .andExpect(jsonPath("$.declarations[1].poolOutcome").value("CARRY_FORWARD"))
                .andExpect(jsonPath("$.declarations[1].carryForwardInstruction.instructionId").value("instruction-1"))
                .andExpect(jsonPath("$.declarations[1].carryForwardInstruction.sourceDividendDeclarationId")
                        .value("pool-tce"))
                .andExpect(jsonPath("$.declarations[1].carryForwardInstruction.targetRaceId").value("race-124"))
                .andExpect(jsonPath("$.declarations[1].carryForwardInstruction.resolutionStatus")
                        .value("RESOLVED_NEXT_RACE_SAME_MEETING"))
                .andExpect(jsonPath("$.declarations[1].carryForwardInstruction.retryable").value(false));

        mockMvc.perform(get("/api/v1/dividends/{sourceDividendDeclarationId}/carry-forward", "pool-tce"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instructionId").value("instruction-1"))
                .andExpect(jsonPath("$.targetRaceId").value("race-124"));

        mockMvc.perform(get("/api/v1/dividends/{sourceDividendDeclarationId}/carry-forward", "missing"))
                .andExpect(status().isNotFound());
    }

    private DividendQueryService.CarryForwardInstructionView instructionView(String instructionId,
                                                                            String sourceDividendDeclarationId,
                                                                            String resolutionStatus,
                                                                            String targetRaceId,
                                                                            boolean retryable) {
        return new DividendQueryService.CarryForwardInstructionView(
                instructionId,
                sourceDividendDeclarationId,
                "race-123",
                "meeting-1",
                "SHA_TIN",
                "HK",
                Instant.parse("2026-05-31T00:00:00Z"),
                1,
                "TIERCE",
                new BigDecimal("123.45"),
                targetRaceId,
                "meeting-1",
                "HK",
                "TIERCE",
                resolutionStatus,
                "resolved",
                retryable,
                Instant.parse("2026-05-31T00:01:00Z"),
                Instant.parse("2026-05-31T00:01:00Z"),
                Instant.parse("2026-05-31T00:01:00Z")
        );
    }
}
