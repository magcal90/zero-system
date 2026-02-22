package com.zero.pool.application.web;

import com.zero.pool.domain.application.service.PoolOddsView;
import com.zero.pool.domain.application.service.PoolReconciliationService;
import com.zero.pool.domain.application.service.PoolReconciliationService.PoolReconciliationRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PoolReconciliationControllerTest {

    @Mock
    private PoolReconciliationService poolReconciliationService;

    @InjectMocks
    private PoolReconciliationController controller;

    @Test
    void returnsReconciliationEntries() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        PoolOddsView view = new PoolOddsView(
                "pool-1",
                "race-1",
                "WIN",
                BigDecimal.TEN,
                BigDecimal.valueOf(8.2),
                "HKD",
                Map.of(1, BigDecimal.valueOf(12.5)),
                Instant.parse("2025-01-01T00:00:00Z")
        );
        Mockito.when(poolReconciliationService.reconcileRace(eq("race-1")))
                .thenReturn(List.of(new PoolReconciliationRecord(view, false)));

        mockMvc.perform(get("/api/v1/pools/reconciliation/races/{raceId}", "race-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].poolId").value("pool-1"))
                .andExpect(jsonPath("$[0].currency").value("HKD"))
                .andExpect(jsonPath("$[0].stale").value(false));
    }
}
