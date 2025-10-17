package com.zero.settlement.application.web;

import com.zero.settlement.application.query.SettlementBetView;
import com.zero.settlement.application.query.SettlementQueryService;
import com.zero.settlement.application.query.SettlementView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SettlementQueryController.class)
class SettlementQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SettlementQueryService queryService;

    @Test
    void returnsSettlementByPool() throws Exception {
        SettlementBetView betView = new SettlementBetView(
                "bet-100",
                "WON",
                new BigDecimal("50.00"),
                BigDecimal.ZERO,
                Instant.parse("2025-01-08T14:10:00Z"),
                "HKD"
        );
        SettlementView view = new SettlementView(
                "sett-100",
                "pool-100",
                new BigDecimal("120.00"),
                4L,
                Instant.parse("2025-01-08T14:15:00Z"),
                "HKD",
                List.of(betView)
        );

        when(queryService.getByPoolId("pool-100")).thenReturn(view);

        mockMvc.perform(get("/api/v1/settlements/pools/{poolId}", "pool-100")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settlementId").value("sett-100"))
                .andExpect(jsonPath("$.bets[0].betId").value("bet-100"));
    }
}

