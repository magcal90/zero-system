package com.zero.orchestrator.application.api.raceportal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RacePortalControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RacePortalService service = new StubRacePortalService();
        RacePortalController controller = new RacePortalController(service);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsRacePortalPayload() throws Exception {
        mockMvc.perform(get("/internal/race-portal/{raceId}", "race-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raceId").value("race-123"))
                .andExpect(jsonPath("$.officialDividends.win").value("2.05"))
                .andExpect(jsonPath("$.approximateDividends.win").value("2.10"))
                .andExpect(jsonPath("$.topInvestedSelections.TCE[0].selectionKey").value("1"))
                .andExpect(jsonPath("$.sourceStatus.dividend.error").value("not-configured"));
    }

    static final class StubRacePortalService extends RacePortalService {
        StubRacePortalService() {
            super(new RacePortalProperties(), new ObjectMapper(), new SimpleMeterRegistry());
        }

        @Override
        public RacePortalSnapshot snapshot(String raceId) {
            return new RacePortalSnapshot(
                    Instant.parse("2026-04-08T01:00:00Z"),
                    raceId,
                    new RacePortalSnapshot.RaceResultSnapshot(raceId, "m1", 3, "RESULTED", "1-2-3", null),
                    new RacePortalSnapshot.OfficialDividendSnapshot("2.05", "1.20", "8.90", "17.00"),
                    new RacePortalSnapshot.ApproxDividendSnapshot("2.10", "1.30", "9.90", "18.50"),
                    Map.of(
                            "TCE", List.of(new RacePortalSnapshot.TopInvestedSelection("TCE", "1", "12.00")),
                            "TRO", List.of(new RacePortalSnapshot.TopInvestedSelection("TRO", "2", "10.00")),
                            "QTT", List.of(new RacePortalSnapshot.TopInvestedSelection("QTT", "3", "8.00"))
                    ),
                    new RacePortalSnapshot.SourceStatus(
                            new RacePortalSnapshot.UpstreamSourceStatus(true, 200, null),
                            new RacePortalSnapshot.UpstreamSourceStatus(true, 200, null),
                            new RacePortalSnapshot.UpstreamSourceStatus(false, null, "not-configured"),
                            "note"
                    )
            );
        }
    }
}
