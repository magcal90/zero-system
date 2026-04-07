package com.zero.orchestrator.application.api.raceportal;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RacePortalService {

    private static final List<String> DIVIDEND_TYPES = List.of("WIN", "PLA", "FCT", "PFT");
    private static final List<String> TOP_TYPES = List.of("TCE", "TRO", "QTT");

    private final RacePortalProperties properties;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    public RacePortalService(RacePortalProperties properties, ObjectMapper objectMapper, MeterRegistry meterRegistry) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
    }

    public RacePortalSnapshot snapshot(String raceId) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();

        UpstreamResponse eventInfo = fetch(client, "event-info", template(properties.getEventInfoRaceUrlTemplate(), raceId));
        UpstreamResponse pool = fetch(client, "pool", template(properties.getPoolReconciliationUrlTemplate(), raceId));
        UpstreamResponse dividend = fetchOptional(client, "dividend", properties.getDividendOfficialUrlTemplate(), raceId);

        RacePortalSnapshot.RaceResultSnapshot raceResult = buildRaceResult(eventInfo.body());
        RacePortalSnapshot.OfficialDividendSnapshot officialDividends = buildOfficialDividends(dividend.body());
        RacePortalSnapshot.ApproxDividendSnapshot approximateDividends = buildApproxDividends(pool.body());
        Map<String, List<RacePortalSnapshot.TopInvestedSelection>> topInvested = buildTopInvested(pool.body());

        String note = "Top invested selections are approximated by inverse estimated dividends from pool reconciliation. "
                + "Official dividends are only shown when race.portal.dividend-official-url-template is configured.";

        return new RacePortalSnapshot(
                Instant.now(),
                raceId,
                raceResult,
                officialDividends,
                approximateDividends,
                topInvested,
                new RacePortalSnapshot.SourceStatus(
                        new RacePortalSnapshot.UpstreamSourceStatus(eventInfo.available(), eventInfo.httpStatus(), eventInfo.error()),
                        new RacePortalSnapshot.UpstreamSourceStatus(pool.available(), pool.httpStatus(), pool.error()),
                        new RacePortalSnapshot.UpstreamSourceStatus(dividend.available(), dividend.httpStatus(), dividend.error()),
                        note
                )
        );
    }

    private UpstreamResponse fetch(HttpClient client, String source, String url) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(properties.getReadTimeout())
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode body = parseJson(response.body());
            boolean available = response.statusCode() >= 200 && response.statusCode() < 300;
            recordFetchMetrics(source, available, sample);
            return new UpstreamResponse(available, response.statusCode(), body, null);
        } catch (Exception ex) {
            recordFetchMetrics(source, false, sample);
            return new UpstreamResponse(false, null, null, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    private UpstreamResponse fetchOptional(HttpClient client, String source, String template, String raceId) {
        if (template == null || template.isBlank()) {
            meterRegistry.counter("zero.race.portal.source.fetch.total", "source", source, "outcome", "not_configured").increment();
            return new UpstreamResponse(false, null, null, "not-configured");
        }
        return fetch(client, source, template(template, raceId));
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

    private RacePortalSnapshot.OfficialDividendSnapshot buildOfficialDividends(JsonNode payload) {
        Map<String, String> byType = extractDividendsByType(payload);
        return new RacePortalSnapshot.OfficialDividendSnapshot(
                byType.get("WIN"),
                byType.get("PLA"),
                byType.get("FCT"),
                byType.get("PFT")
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

    private Map<String, String> extractDividendsByType(JsonNode payload) {
        Map<String, String> result = new LinkedHashMap<>();
        if (payload == null || payload.isNull()) {
            return result;
        }

        JsonNode typedNode = payload.get("dividendsByType");
        if (typedNode == null || !typedNode.isObject()) {
            typedNode = payload.get("dividends");
        }
        if (typedNode != null && typedNode.isObject()) {
            for (Map.Entry<String, JsonNode> entry : typedNode.properties()) {
                String normalized = normalizePoolType(entry.getKey());
                if (normalized == null) {
                    continue;
                }
                JsonNode value = entry.getValue();
                String rendered = value == null ? null : value.asText(null);
                if (rendered != null) {
                    result.put(normalized, rendered);
                }
            }
        }

        JsonNode entries = payload.get("declarations");
        if (entries == null || !entries.isArray()) {
            entries = payload.get("items");
        }
        if (entries != null && entries.isArray()) {
            for (JsonNode row : entries) {
                String poolType = normalizePoolType(text(row, "poolType"));
                if (poolType == null) {
                    continue;
                }
                String value = text(row, "dividend");
                if (value == null) {
                    value = text(row, "declaredDividend");
                }
                if (value != null) {
                    result.putIfAbsent(poolType, value);
                }
            }
        }
        return result;
    }

    private String normalizePoolType(String input) {
        if (input == null) {
            return null;
        }
        String upper = input.trim().toUpperCase();
        return switch (upper) {
            case "WIN" -> "WIN";
            case "PLA", "PLACE" -> "PLA";
            case "FCT", "FORECAST" -> "FCT";
            case "PFT", "PLACE_FORECAST" -> "PFT";
            default -> null;
        };
    }

    private void recordFetchMetrics(String source, boolean available, Timer.Sample sample) {
        String outcome = available ? "up" : "down";
        meterRegistry.counter("zero.race.portal.source.fetch.total", "source", source, "outcome", outcome).increment();
        sample.stop(Timer.builder("zero.race.portal.source.fetch.latency")
                .tag("source", source)
                .tag("outcome", outcome)
                .register(meterRegistry));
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
