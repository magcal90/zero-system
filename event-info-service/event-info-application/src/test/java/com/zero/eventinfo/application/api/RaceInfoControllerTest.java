package com.zero.eventinfo.application.api;

import com.zero.eventinfo.application.api.dto.RaceViewResponse;
import com.zero.eventinfo.application.query.RaceQueryService;
import com.zero.eventinfo.domain.model.RacePhase;
import com.zero.eventinfo.domain.model.RaceView;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RaceInfoController.class)
@AutoConfigureMockMvc(addFilters = false)
class RaceInfoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RaceQueryService raceQueryService;

    @Test
    void returnsRaceView() throws Exception {
        UUID raceId = UUID.randomUUID();
        RaceView view = RaceView.schedule(
                raceId,
                UUID.randomUUID(),
                4,
                OffsetDateTime.now(ZoneOffset.UTC),
                "Feature",
                "Kranji",
                Instant.now());
        when(raceQueryService.getRace(raceId)).thenReturn(view);

        mockMvc.perform(get("/api/v1/event-info/races/" + raceId)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.raceId").value(raceId.toString()))
                .andExpect(jsonPath("$.phase").value(RacePhase.SCHEDULED.name()))
                .andExpect(jsonPath("$.meetingName").value("Feature"));
    }

    @Test
    void listsUpcomingRaces() throws Exception {
        UUID raceId = UUID.randomUUID();
        RaceView view = RaceView.schedule(
                raceId,
                UUID.randomUUID(),
                6,
                OffsetDateTime.now(ZoneOffset.UTC),
                "Evening",
                "Kranji",
                Instant.now());
        when(raceQueryService.getUpcoming(any(), any())).thenReturn(List.of(view));

        mockMvc.perform(get("/api/v1/event-info/races")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].raceNumber").value(6));
    }
}
