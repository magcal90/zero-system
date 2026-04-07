package com.zero.orchestrator.application.api.raceportal;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RacePortalService {

    private static final List<String> DIVIDEND_TYPES = List.of("WIN", "PLA", "FCT", "PFT");
    private static final List<String> TOP_TYPES = List.of("TCE", "TRO", "QTT");

    private final RacePortalProperties properties;
    private final ObjectMapper objectMapper;

    public RacePortalService(RacePortalProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public RacePortalSnapshot snapshot(String raceId) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();

        UpstreamResponse eventInfo = fetch(client, template(properties.getEventInfoRaceUrlTemplate(), raceId));
        UpstreamResponse pool = fetch(client, template(properties.getPoolReconciliationUrlTemplate(), raceId));

        RacePortalSnapshot.RaceResultSnapshot raceResult = buildRaceResult(eventInfo.body());
        RacePortalSnapshot.ApproxDividendSnapshot approximateDividends = buildApproxDividends(pool.body());
        Map<String, List<RacePortalSnapshot.TopInvestedSelection>> topInvested = buildTopInvested(pool.body());

        String note = "Top invested selections are approximated by inverse estimated dividends from pool reconciliation.";

        return new RacePortalSnapshot(
                Instant.now(),
                raceId,
                raceResult,
                approximateDividends,
                topInvested,
                new RacePortalSnapshot.SourceStatus(
                        new RacePortalSnapshot.UpstreamSourceStatus(eventInfo.available(), eventInfo.httpStatus(), eventInfo.error()),
                        new RacePortalSnapshot.UpstreamSourceStatus(pool.available(), pool.httpStatus(), pool.error()),
                        note
                )
        );
    }

    private UpstreamResponse fetch(HttpClient client, String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(properties.getReadTimeout())
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode body = parseJson(response.body());
            boolean available = response.statusCode() >= 200 && response.statusCode() < 300;
            return new UpstreamResponse(available, response.statusCode(), body, null);
        } catch (Exception ex) {
            return new UpstreamResponse(false, null, null, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    private JsonNode parseJson(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (Exception ex) {
            return null;
        }
    }

    private String template(String template, String raceId) {
        return template.replace("{raceId}", raceId);
    }

    private RacePortalSnapshot.RaceResultSnapshot buildRaceResult(JsonNode eventInfo) {
        if (eventInfo == null || !eventInfo.isObject()) {
            return new RacePortalSnapshot.RaceResultSnapshot(null, null, null, null, null, null);
        }
        return new RacePortalSnapshot.RaceResultSnapshot(
                text(eventInfo, "raceId"),
                text(eventInfo, "meetingId"),
                integer(eventInfo, "raceNumber"),
                text(eventInfo, "phase"),
                text(eventInfo, "result"),
                eventInfo
        );
    }

    private RacePortalSnapshot.ApproxDividendSnapshot buildApproxDividends(JsonNode poolPayload) {
        Map<String, String> bestByType = new HashMap<>();
        if (poolPayload != null && poolPayload.isArray()) {
            for (JsonNode row : poolPayload) {
                String poolType = text(row, "poolType");
                if (poolType == null || !DIVIDEND_TYPES.contains(poolType)) {
                    continue;
                }
                JsonNode dividends = row.get("estimatedDividends");
                if (dividends == null || !dividends.isObject()) {
                    continue;
                }
                String minDividend = minDividend(dividends);
                if (minDividend != null) {
                    bestByType.put(poolType, minDividend);
                }
            }
        }
        return new RacePortalSnapshot.ApproxDividendSnapshot(
                bestByType.get("WIN"),
                bestByType.get("PLA"),
                bestByType.get("FCT"),
                bestByType.get("PFT")
        );
    }

    private Map<String, List<RacePortalSnapshot.TopInvestedSelection>> buildTopInvested(JsonNode poolPayload) {
        Map<String, List<RacePortalSnapshot.TopInvestedSelection>> result = new HashMap<>();
        for (String poolType : TOP_TYPES) {
            result.put(poolType, List.of());
        }
        if (poolPayload == null || !poolPayload.isArray()) {
            return result;
        }

        for (JsonNode row : poolPayload) {
            String poolType = text(row, "poolType");
            if (poolType == null || !TOP_TYPES.contains(poolType)) {
                continue;
            }
            JsonNode dividends = row.get("estimatedDividends");
            if (dividends == null || !dividends.isObject()) {
                continue;
            }
            List<RacePortalSnapshot.TopInvestedSelection> entries = new ArrayList<>();
            for (Map.Entry<String, JsonNode> entry : dividends.properties()) {
                JsonNode value = entry.getValue();
                entries.add(new RacePortalSnapshot.TopInvestedSelection(
                        poolType,
                        entry.getKey(),
                        value == null ? null : value.asText(null)
                ));
            }
            entries = entries.stream()
                    .filter(item -> item.estimatedDividend() != null)
                    .sorted(Comparator.comparing(item -> decimal(item.estimatedDividend())))
                    .limit(3)
                    .toList();
            result.put(poolType, entries);
        }
        return result;
    }

    private String minDividend(JsonNode dividends) {
        BigDecimal min = null;
        for (Map.Entry<String, JsonNode> entry : dividends.properties()) {
            BigDecimal value = decimal(entry.getValue() == null ? null : entry.getValue().asText(null));
            if (value == null) {
                continue;
            }
            if (min == null || value.compareTo(min) < 0) {
                min = value;
            }
        }
        return min == null ? null : min.toPlainString();
    }

    private BigDecimal decimal(String value) {
        try {
            return value == null ? null : new BigDecimal(value);
        } catch (Exception ex) {
            return null;
        }
    }

    private String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value == null ? null : value.asText(null);
    }

    private Integer integer(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value == null || !value.isInt() ? null : value.asInt();
    }

    private record UpstreamResponse(
            boolean available,
            Integer httpStatus,
            JsonNode body,
            String error
    ) {
    }
}
