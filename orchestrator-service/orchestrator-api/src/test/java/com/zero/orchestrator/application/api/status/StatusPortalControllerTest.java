package com.zero.orchestrator.application.api.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StatusPortalControllerTest {

    private MockMvc mockMvc;
    private StatusPortalService statusPortalService;

    @BeforeEach
    void setUp() {
        statusPortalService = mock(StatusPortalService.class);
        StatusPortalController controller = new StatusPortalController(statusPortalService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void returnsSnapshotPayload() throws Exception {
        StatusPortalSnapshot snapshot = new StatusPortalSnapshot(
                Instant.parse("2026-04-07T15:00:00Z"),
                "UP",
                List.of(new StatusPortalSnapshot.ServiceHealthSnapshot(
                        "wallet",
                        "http://wallet-service:8080/actuator/health",
                        "UP",
                        200,
                        "UP",
                        42L,
                        null
                )),
                new StatusPortalSnapshot.GateSummarySnapshot(
                        "/tmp/mvp2-readiness-summary.json",
                        true,
                        "PASS",
                        "strict",
                        0,
                        null,
                        null,
                        null
                ),
                new StatusPortalSnapshot.AlertSnapshot(true, true, 0, 0, null),
                List.of()
        );
        when(statusPortalService.snapshot()).thenReturn(snapshot);

        mockMvc.perform(get("/internal/status-portal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").value("UP"))
                .andExpect(jsonPath("$.services[0].service").value("wallet"))
                .andExpect(jsonPath("$.readinessGate.status").value("PASS"));
    }
}
