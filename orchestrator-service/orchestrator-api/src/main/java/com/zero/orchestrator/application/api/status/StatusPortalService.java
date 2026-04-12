package com.zero.orchestrator.application.api.status;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
public class StatusPortalService {

    private static final String STATUS_UP = "UP";
    private static final String STATUS_DOWN = "DOWN";
    private static final String STATUS_UNKNOWN = "UNKNOWN";

    private final StatusPortalProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public StatusPortalService(StatusPortalProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
    }

    public StatusPortalSnapshot snapshot() {
        List<StatusPortalSnapshot.ServiceHealthSnapshot> services = new ArrayList<>();
        for (Map.Entry<String, String> entry : properties.getTargets().entrySet()) {
            services.add(fetchServiceHealth(httpClient, entry.getKey(), entry.getValue()));
        }

        StatusPortalSnapshot.GateSummarySnapshot gateSummary = readGateSummary(properties.getGateSummaryPath());
        StatusPortalSnapshot.AlertSnapshot alerts = readAlerts(httpClient);
        List<StatusPortalSnapshot.IncidentSnapshot> incidents = readIncidentHistory();
        String overallStatus = computeOverallStatus(services, gateSummary);

        return new StatusPortalSnapshot(Instant.now(), overallStatus, services, gateSummary, alerts, incidents);
    }

    private StatusPortalSnapshot.ServiceHealthSnapshot fetchServiceHealth(HttpClient client, String service, String url) {
        Instant startedAt = Instant.now();
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(properties.getReadTimeout())
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            long durationMs = Instant.now().toEpochMilli() - startedAt.toEpochMilli();

            String healthStatus = extractHealthStatus(response.body());
            String availability = (response.statusCode() == 200 && STATUS_UP.equalsIgnoreCase(healthStatus))
                    ? STATUS_UP
                    : STATUS_DOWN;
            return new StatusPortalSnapshot.ServiceHealthSnapshot(
                    service,
                    url,
                    availability,
                    response.statusCode(),
                    healthStatus,
                    durationMs,
                    null
            );
        } catch (Exception ex) {
            long durationMs = Instant.now().toEpochMilli() - startedAt.toEpochMilli();
            return new StatusPortalSnapshot.ServiceHealthSnapshot(
                    service,
                    url,
                    STATUS_DOWN,
                    null,
                    STATUS_UNKNOWN,
                    durationMs,
                    ex.getClass().getSimpleName() + ": " + ex.getMessage()
            );
        }
    }

    private String extractHealthStatus(String body) {
        try {
            JsonNode node = objectMapper.readTree(body);
            JsonNode statusNode = node.get("status");
            String status = scalarText(statusNode);
            return status == null ? STATUS_UNKNOWN : status;
        } catch (Exception ex) {
            return STATUS_UNKNOWN;
        }
    }

    private StatusPortalSnapshot.GateSummarySnapshot readGateSummary(String gateSummaryPath) {
        Path path = Path.of(gateSummaryPath);
        if (!Files.exists(path)) {
            return new StatusPortalSnapshot.GateSummarySnapshot(
                    gateSummaryPath, false, STATUS_UNKNOWN, null, null, null, null, "file not found"
            );
        }

        try {
            String content = Files.readString(path);
            JsonNode root = objectMapper.readTree(content);
            return new StatusPortalSnapshot.GateSummarySnapshot(
                    gateSummaryPath,
                    true,
                    text(root, "status"),
                    text(root, "mode"),
                    integer(root, "failedCount"),
                    text(root, "failedPhase"),
                    root,
                    null
            );
        } catch (IOException ex) {
            return new StatusPortalSnapshot.GateSummarySnapshot(
                    gateSummaryPath,
                    false,
                    STATUS_UNKNOWN,
                    null,
                    null,
                    null,
                    null,
                    ex.getClass().getSimpleName() + ": " + ex.getMessage()
            );
        }
    }

    private Integer integer(JsonNode node, String field) {
        JsonNode target = node.get(field);
        return target == null || !target.isInt() ? null : target.asInt();
    }

    private String text(JsonNode node, String field) {
        JsonNode target = node.get(field);
        return scalarText(target);
    }

    private String text(JsonNode node, String field1, String field2) {
        JsonNode level1 = node.get(field1);
        if (level1 == null || !level1.isObject()) {
            return null;
        }
        JsonNode level2 = level1.get(field2);
        return scalarText(level2);
    }

    private String scalarText(JsonNode value) {
        if (value == null || value.isMissingNode() || value.isNull()) {
            return null;
        }
        String text = value.stringValue();
        if (text != null) {
            return text;
        }
        if (value.isNumber()) {
            return value.numberValue().toString();
        }
        if (value.isBoolean()) {
            return Boolean.toString(value.booleanValue());
        }
        return null;
    }

    private String computeOverallStatus(List<StatusPortalSnapshot.ServiceHealthSnapshot> services,
                                        StatusPortalSnapshot.GateSummarySnapshot gateSummary) {
        boolean anyServiceDown = services.stream().anyMatch(service -> STATUS_DOWN.equals(service.availability()));
        if (anyServiceDown) {
            return STATUS_DOWN;
        }
        if (!gateSummary.available()) {
            return "DEGRADED";
        }
        if ("FAIL".equalsIgnoreCase(gateSummary.status())) {
            return "DEGRADED";
        }
        return STATUS_UP;
    }

    private StatusPortalSnapshot.AlertSnapshot readAlerts(HttpClient client) {
        if (!properties.isAlertManagerEnabled()) {
            return new StatusPortalSnapshot.AlertSnapshot(false, false, null, null, null);
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getAlertManagerApiUrl()))
                    .timeout(properties.getReadTimeout())
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return new StatusPortalSnapshot.AlertSnapshot(true, false, null, null, "HTTP " + response.statusCode());
            }
            JsonNode root = objectMapper.readTree(response.body());
            if (!root.isArray()) {
                return new StatusPortalSnapshot.AlertSnapshot(true, false, null, null, "unexpected payload");
            }
            int total = root.size();
            int firing = 0;
            for (JsonNode node : root) {
                String state = text(node, "status", "state");
                if ("active".equalsIgnoreCase(state) || "firing".equalsIgnoreCase(state)) {
                    firing++;
                }
            }
            return new StatusPortalSnapshot.AlertSnapshot(true, true, firing, total, null);
        } catch (Exception ex) {
            return new StatusPortalSnapshot.AlertSnapshot(
                    true,
                    false,
                    null,
                    null,
                    ex.getClass().getSimpleName() + ": " + ex.getMessage()
            );
        }
    }

    private List<StatusPortalSnapshot.IncidentSnapshot> readIncidentHistory() {
        Path historyDir = Paths.get(properties.getIncidentHistoryDir());
        if (!Files.isDirectory(historyDir)) {
            return List.of();
        }

        List<StatusPortalSnapshot.IncidentSnapshot> snapshots = new ArrayList<>();
        try (Stream<Path> stream = Files.list(historyDir)) {
            List<Path> files = stream
                    .filter(path -> path.getFileName().toString().matches(globToRegex(properties.getIncidentHistoryGlob())))
                    .sorted((left, right) -> {
                        try {
                            return Files.getLastModifiedTime(right).compareTo(Files.getLastModifiedTime(left));
                        } catch (IOException ex) {
                            return 0;
                        }
                    })
                    .limit(Math.max(1, properties.getIncidentHistoryLimit()))
                    .toList();

            for (Path file : files) {
                try {
                    JsonNode root = objectMapper.readTree(Files.readString(file));
                    snapshots.add(new StatusPortalSnapshot.IncidentSnapshot(
                            file.getFileName().toString(),
                            text(root, "generatedAt"),
                            text(root, "status"),
                            text(root, "mode"),
                            integer(root, "failedCount"),
                            text(root, "failedPhase")
                    ));
                } catch (Exception ignored) {
                    // keep portal resilient when one history file is malformed
                }
            }
        } catch (IOException ignored) {
            return List.of();
        }
        return snapshots;
    }

    private String globToRegex(String glob) {
        return "^" + glob.replace(".", "\\.").replace("*", ".*") + "$";
    }
}
