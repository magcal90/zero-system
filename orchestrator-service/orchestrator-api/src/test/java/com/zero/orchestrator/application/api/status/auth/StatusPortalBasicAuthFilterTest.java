package com.zero.orchestrator.application.api.status.auth;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StatusPortalBasicAuthFilterTest {

    @Test
    void rejectsWhenAuthEnabledAndMissingHeader() throws Exception {
        MockMvc mvc = buildMvc(true, "ops", "secret");
        mvc.perform(get("/internal/status-portal")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void allowsWhenAuthDisabled() throws Exception {
        MockMvc mvc = buildMvc(false, "", "");
        mvc.perform(get("/internal/status-portal")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void allowsWhenAuthEnabledAndValidCredentials() throws Exception {
        MockMvc mvc = buildMvc(true, "ops", "secret");
        String auth = basic("ops", "secret");
        mvc.perform(get("/internal/status-portal")
                        .header("Authorization", auth)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    private MockMvc buildMvc(boolean enabled, String username, String password) {
        StatusPortalAuthProperties props = new StatusPortalAuthProperties();
        props.setEnabled(enabled);
        props.setUsername(username);
        props.setPassword(password);

        StatusPortalBasicAuthFilter filter = new StatusPortalBasicAuthFilter(props);
        return MockMvcBuilders.standaloneSetup(new StubController())
                .addFilters(filter)
                .build();
    }

    private String basic(String username, String password) {
        String token = Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
        return "Basic " + token;
    }

    @Controller
    static class StubController {
        @GetMapping("/internal/status-portal")
        @ResponseBody
        String ok() {
            return "ok";
        }
    }
}
