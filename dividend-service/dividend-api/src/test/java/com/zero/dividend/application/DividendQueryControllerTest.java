package com.zero.dividend.application;

import com.zero.dividend.domain.application.service.DividendQueryService;
import com.zero.dividend.domain.application.service.DividendReadPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DividendQueryControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        DividendReadPort readPort = raceId -> List.of(
                new DividendReadPort.DeclaredDividendView(
                        "pool-win",
                        raceId,
                        "WIN",
                        Instant.parse("2026-04-08T00:00:00Z"),
                        Map.of(1, new BigDecimal("2.05")),
                        "v1",
                        "DOWN",
                        "HKD"
                ),
                new DividendReadPort.DeclaredDividendView(
                        "pool-place",
                        raceId,
                        "PLACE",
                        Instant.parse("2026-04-08T00:00:01Z"),
                        Map.of(1, new BigDecimal("1.20")),
                        "v1",
                        "DOWN",
                        "HKD"
                )
        );
        DividendQueryController controller = new DividendQueryController(new DividendQueryService(readPort));
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsDividendsByRace() throws Exception {
        mockMvc.perform(get("/api/v1/dividends/races/{raceId}", "race-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raceId").value("race-123"))
                .andExpect(jsonPath("$.dividendsByType.WIN").value("2.05"))
                .andExpect(jsonPath("$.dividendsByType.PLA").value("1.20"))
                .andExpect(jsonPath("$.declarations[0].poolId").value("pool-win"));
    }
}
