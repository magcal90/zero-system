package com.zero.eventinfo.application.api;

import com.zero.eventinfo.application.query.RaceQueryService;
import com.zero.eventinfo.domain.model.RacePhase;
import com.zero.eventinfo.domain.model.RaceView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.accept.ApiVersionStrategy;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RaceInfoControllerTest {

    private MockMvc mockMvc;

    private RaceQueryService raceQueryService;

    @BeforeEach
    void setUp() {
        raceQueryService = mock(RaceQueryService.class);
        RaceInfoController controller = new RaceInfoController(raceQueryService);
        JsonMapper jsonMapper = JsonMapper.builder().findAndAddModules().build();

        ApiVersionConfigurerBridge configurer = new ApiVersionConfigurerBridge();
        configurer.useRequestHeader("API-Version");
        configurer.setDefaultVersion("1.0");
        configurer.addSupportedVersions("1.0");
        ApiVersionStrategy apiVersionStrategy = configurer.apiVersionStrategy();

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setApiVersionStrategy(apiVersionStrategy)
                .setMessageConverters(new JacksonJsonHttpMessageConverter(jsonMapper))
                .build();
    }

    private static final class ApiVersionConfigurerBridge extends ApiVersionConfigurer {
        private ApiVersionStrategy apiVersionStrategy() {
            return getApiVersionStrategy();
        }
    }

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
