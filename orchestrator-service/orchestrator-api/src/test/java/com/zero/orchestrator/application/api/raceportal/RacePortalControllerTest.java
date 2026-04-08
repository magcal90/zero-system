package com.zero.orchestrator.application.api.raceportal;

import com.zero.orchestrator.application.api.exception.WorkflowExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RacePortalControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RacePortalService service = new StubRacePortalService();
        RacePortalController controller = new RacePortalController(service, new SimpleMeterRegistry());
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new WorkflowExceptionHandler())
                .build();
    }

    @Test
    void returnsRacePortalPayload() throws Exception {
        mockMvc.perform(get("/internal/race-portal/{raceId}", "race-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raceId").value("race-123"))
                .andExpect(jsonPath("$.officialDividends.win").value("2.05"))
                .andExpect(jsonPath("$.approximateDividends.win").value("2.10"))
                .andExpect(jsonPath("$.topInvestedSelections.TCE[0].selectionKey").value("1"))
                .andExpect(jsonPath("$.sourceStatus.dividend.error").value("not-configured"))
                .andExpect(jsonPath("$.diagnostics.statusPortalUrl").value("/internal/status-portal/index.html"));
    }

    @Test
    void supportsRefreshBypassOnSnapshot() throws Exception {
        mockMvc.perform(get("/internal/race-portal/{raceId}", "race-123")
                        .param("refresh", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raceId").value("race-123"));
    }

    @Test
    void resolvesRaceByMeetingAndNumber() throws Exception {
        mockMvc.perform(get("/internal/race-portal/lookup")
                        .param("meetingId", "m1")
                        .param("raceNumber", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raceId").value("race-123"));
    }

    @Test
    void returnsMeetingComparison() throws Exception {
        mockMvc.perform(get("/internal/race-portal/compare")
                        .param("meetingId", "m1")
                        .param("limit", "2")
                        .param("offset", "1")
                        .param("sort", "raceNumber_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meetingId").value("m1"))
                .andExpect(jsonPath("$.totalRaces").value(1))
                .andExpect(jsonPath("$.offset").value(1))
                .andExpect(jsonPath("$.sort").value("raceNumber_asc"))
                .andExpect(jsonPath("$.rows[0].raceId").value("race-123"));
    }

    @Test
    void rejectsInvalidLookupInput() throws Exception {
        mockMvc.perform(get("/internal/race-portal/lookup")
                        .param("meetingId", "m1$")
                        .param("raceNumber", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidCompareInput() throws Exception {
        mockMvc.perform(get("/internal/race-portal/compare")
                        .param("meetingId", "m1")
                        .param("limit", "99")
                        .param("offset", "-1")
                        .param("sort", "bad"))
                .andExpect(status().isBadRequest());
    }

    static final class StubRacePortalService extends RacePortalService {
        StubRacePortalService() {
            super(new RacePortalProperties(), new ObjectMapper(), new SimpleMeterRegistry());
        }

        @Override
        public RacePortalSnapshot snapshot(String raceId, boolean refresh) {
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
                    ),
                    new RacePortalSnapshot.DiagnosticsSnapshot(
                            "/internal/status-portal/index.html",
                            "/tmp/mvp2-readiness-summary.json",
                            true,
                            "/tmp/race-portal-runtime-smoke.json",
                            false
                    )
            );
        }

        @Override
        public Optional<RacePortalSnapshot> snapshotByMeetingAndRaceNumber(String meetingId, int raceNumber, boolean refresh) {
            if ("m1".equals(meetingId) && raceNumber == 3) {
                return Optional.of(snapshot("race-123", refresh));
            }
            return Optional.empty();
        }

        @Override
        public RacePortalMeetingComparison compareMeeting(String meetingId, int limit, int offset, String sort, boolean refresh) {
            return new RacePortalMeetingComparison(
                    Instant.parse("2026-04-08T01:00:00Z"),
                    meetingId,
                    1,
                    limit,
                    offset,
                    sort,
                    List.of(new RacePortalMeetingComparison.RaceComparisonRow(
                            "race-123",
                            3,
                            new RacePortalSnapshot.OfficialDividendSnapshot("2.05", "1.20", "8.90", "17.00"),
                            new RacePortalSnapshot.ApproxDividendSnapshot("2.10", "1.30", "9.90", "18.50"),
                            Map.of("WIN", "-0.05")
                    ))
            );
        }
    }
}
