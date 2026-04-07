package com.zero.orchestrator.application.api.status;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatusPortalServiceTest {

    @Test
    void reportsMissingGateSummaryAsUnavailable() throws Exception {
        StatusPortalProperties props = new StatusPortalProperties();
        props.setTargets(Map.of());
        props.setGateSummaryPath("/tmp/does-not-exist-status-portal.json");
        props.setConnectTimeout(Duration.ofSeconds(1));
        props.setReadTimeout(Duration.ofSeconds(1));

        StatusPortalService service = new StatusPortalService(props, new ObjectMapper());
        StatusPortalSnapshot snapshot = service.snapshot();

        assertEquals("DEGRADED", snapshot.overallStatus());
        assertFalse(snapshot.readinessGate().available());
        assertEquals("file not found", snapshot.readinessGate().error());
    }

    @Test
    void reportsAlertManagerUnavailableWhenEnabledButUnreachable() throws Exception {
        Path historyDir = Files.createTempDirectory("status-portal-history");
        Files.writeString(historyDir.resolve("mvp2-readiness-summary-1.json"),
                "{\"generatedAt\":\"2026-04-08T00:00:00Z\",\"status\":\"PASS\",\"mode\":\"strict\",\"failedCount\":0}",
                StandardCharsets.UTF_8);

        StatusPortalProperties props = new StatusPortalProperties();
        props.setTargets(new LinkedHashMap<>());
        props.setGateSummaryPath(createGateSummaryFile("PASS"));
        props.setAlertManagerEnabled(true);
        props.setAlertManagerApiUrl("http://[invalid");
        props.setIncidentHistoryDir(historyDir.toString());
        props.setConnectTimeout(Duration.ofSeconds(1));
        props.setReadTimeout(Duration.ofSeconds(1));

        StatusPortalService service = new StatusPortalService(props, new ObjectMapper());
        StatusPortalSnapshot snapshot = service.snapshot();

        assertTrue(snapshot.alerts().enabled());
        assertFalse(snapshot.alerts().available());
        assertNotNull(snapshot.alerts().error());
        assertFalse(snapshot.incidents().isEmpty());
    }

    private String createGateSummaryFile(String status) throws Exception {
        Path file = Files.createTempFile("mvp2-readiness-summary", ".json");
        Files.writeString(file, "{\"status\":\"" + status + "\",\"mode\":\"strict\",\"failedCount\":0}", StandardCharsets.UTF_8);
        return file.toString();
    }
}
