package com.zero.settlement.application.web;

import com.zero.settlement.application.query.SettlementBetView;
import com.zero.settlement.application.query.SettlementQueryService;
import com.zero.settlement.application.query.SettlementView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SettlementQueryControllerTest {

    @Mock
    private SettlementQueryService queryService;

    @InjectMocks
    private SettlementQueryController controller;

    @Test
    void returnsSettlementByPool() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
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

    @Test
    void returnsSettlementByBetId() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        SettlementView view = new SettlementView(
                "sett-200",
                "pool-200",
                new BigDecimal("300.00"),
                2L,
                Instant.parse("2025-01-08T15:00:00Z"),
                "HKD",
                List.of()
        );

        when(queryService.getByBetId("bet-200")).thenReturn(view);

        mockMvc.perform(get("/api/v1/settlements/bets/{betId}", "bet-200")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settlementId").value("sett-200"));
    }

    @Test
    void returnsSettlementByCorrelationId() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        SettlementView view = new SettlementView(
                "sett-corr-200",
                "pool-corr-200",
                new BigDecimal("300.00"),
                2L,
                Instant.parse("2025-01-08T15:00:00Z"),
                "HKD",
                List.of()
        );

        when(queryService.getByCorrelationId("online-sale-req-corr-200")).thenReturn(view);

        mockMvc.perform(get("/api/v1/settlements/correlations/{correlationId}", "online-sale-req-corr-200")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settlementId").value("sett-corr-200"));
    }

    @Test
    void returnsSettlementByRequestIdAlias() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        SettlementView view = new SettlementView(
                "sett-req-200",
                "pool-req-200",
                new BigDecimal("300.00"),
                2L,
                Instant.parse("2025-01-08T15:00:00Z"),
                "HKD",
                List.of()
        );

        when(queryService.getByRequestId("online-sale-req-200")).thenReturn(view);

        mockMvc.perform(get("/api/v1/settlements/requests/{requestId}", "online-sale-req-200")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settlementId").value("sett-req-200"));
    }
}
