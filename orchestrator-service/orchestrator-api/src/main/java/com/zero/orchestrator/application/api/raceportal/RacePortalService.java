package com.zero.orchestrator.application.api.raceportal;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.observation.annotation.Observed;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RacePortalService {

    private static final List<String> DIVIDEND_TYPES = List.of("WIN", "PLA", "FCT", "PFT");
    private static final List<String> TOP_TYPES = List.of("TCE", "TRO", "QTT");

    private final RacePortalProperties properties;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;
    private final HttpClient httpClient;
    private final Map<String, CacheEntry<RacePortalSnapshot>> snapshotCache = new ConcurrentHashMap<>();
    private final Map<String, CacheEntry<RacePortalMeetingComparison>> meetingComparisonCache = new ConcurrentHashMap<>();
    private final DistributionSummary compareRowsSummary;

    public RacePortalService(RacePortalProperties properties, ObjectMapper objectMapper, MeterRegistry meterRegistry) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
        this.compareRowsSummary = DistributionSummary.builder("zero.race.portal.compare.rows")
                .description("Row count returned by race portal meeting comparison endpoint")
                .register(meterRegistry);
        Gauge.builder("zero.race.portal.cache.entries", snapshotCache, Map::size)
                .description("Current in-memory race portal cache entries")
                .tag("entity", "snapshot")
                .register(meterRegistry);
        Gauge.builder("zero.race.portal.cache.entries", meetingComparisonCache, Map::size)
                .description("Current in-memory race portal cache entries")
                .tag("entity", "meeting_comparison")
                .register(meterRegistry);
    }

    @Observed(name = "zero.race_portal.snapshot", contextualName = "race-portal.snapshot")
    public RacePortalSnapshot snapshot(String raceId, boolean refresh) {
        if (!refresh) {
            RacePortalSnapshot cached = cacheGet(snapshotCache, raceId);
            if (cached != null) {
                meterRegistry.counter("zero.race.portal.cache.hit.total", "entity", "snapshot").increment();
                return cached;
            }
            meterRegistry.counter("zero.race.portal.cache.miss.total", "entity", "snapshot").increment();
        } else {
            meterRegistry.counter("zero.race.portal.cache.bypass.total", "entity", "snapshot").increment();
        }
        RacePortalSnapshot computed = computeSnapshot(raceId);
        cachePut(snapshotCache, raceId, computed);
        return computed;
    }

    public RacePortalSnapshot snapshot(String raceId) {
        return snapshot(raceId, false);
    }

    private RacePortalSnapshot computeSnapshot(String raceId) {
        UpstreamResponse eventInfo = fetch(httpClient, "event-info", template(properties.getEventInfoRaceUrlTemplate(), raceId));
        UpstreamResponse pool = fetch(httpClient, "pool", template(properties.getPoolReconciliationUrlTemplate(), raceId));
        UpstreamResponse dividend = fetchOptional(httpClient, "dividend", properties.getDividendOfficialUrlTemplate(), raceId);

        RacePortalSnapshot.RaceResultSnapshot raceResult = buildRaceResult(eventInfo.body());
        RacePortalSnapshot.OfficialDividendSnapshot officialDividends = buildOfficialDividends(dividend.body());
        RacePortalSnapshot.ApproxDividendSnapshot approximateDividends = buildApproxDividends(pool.body());
        Map<String, List<RacePortalSnapshot.TopInvestedSelection>> topInvested = buildTopInvested(pool.body());

        String note = "Top invested selections are approximated by inverse estimated dividends from pool reconciliation. "
                + "Official dividends are fetched from race.portal.dividend-official-url-template.";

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
                ),
                new RacePortalSnapshot.DiagnosticsSnapshot(
                        properties.getStatusPortalIndexUrl(),
                        properties.getReadinessSummaryPath(),
                        fileExists(properties.getReadinessSummaryPath()),
                        properties.getRuntimeSmokeEvidencePath(),
                        fileExists(properties.getRuntimeSmokeEvidencePath())
                )
        );
    }

    public Optional<RacePortalSnapshot> snapshotByMeetingAndRaceNumber(String meetingId, int raceNumber, boolean refresh) {
        Optional<String> raceId = resolveRaceId(meetingId, raceNumber);
        return raceId.map(id -> snapshot(id, refresh));
    }

    public Optional<RacePortalSnapshot> snapshotByMeetingAndRaceNumber(String meetingId, int raceNumber) {
        return snapshotByMeetingAndRaceNumber(meetingId, raceNumber, false);
    }

    @Observed(name = "zero.race_portal.compare_meeting", contextualName = "race-portal.compare-meeting")
    public RacePortalMeetingComparison compareMeeting(String meetingId, int limit, int offset, String sort, boolean refresh) {
        int boundedLimit = Math.max(1, Math.min(limit, 50));
        int boundedOffset = Math.max(0, offset);
        String resolvedSort = normalizeSort(sort);
        String cacheKey = meetingId + "|" + boundedLimit + "|" + boundedOffset + "|" + resolvedSort;
        if (!refresh) {
            RacePortalMeetingComparison cached = cacheGet(meetingComparisonCache, cacheKey);
            if (cached != null) {
                meterRegistry.counter("zero.race.portal.cache.hit.total", "entity", "meeting_comparison").increment();
                return cached;
            }
            meterRegistry.counter("zero.race.portal.cache.miss.total", "entity", "meeting_comparison").increment();
        } else {
            meterRegistry.counter("zero.race.portal.cache.bypass.total", "entity", "meeting_comparison").increment();
        }

        List<JsonNode> meetingRaces = fetchMeetingRaces(httpClient, meetingId);
        Comparator<JsonNode> comparator = Comparator.comparing((JsonNode row) -> integer(row, "raceNumber"), Comparator.nullsLast(Integer::compareTo));
        if ("raceNumber_desc".equals(resolvedSort)) {
            comparator = comparator.reversed();
        }
        List<RacePortalMeetingComparison.RaceComparisonRow> rows = meetingRaces.stream()
                .sorted(comparator)
                .skip(boundedOffset)
                .limit(boundedLimit)
                .map(row -> buildComparisonRow(text(row, "raceId"), integer(row, "raceNumber")))
                .filter(java.util.Objects::nonNull)
                .toList();
        RacePortalMeetingComparison comparison = new RacePortalMeetingComparison(
                Instant.now(),
                meetingId,
                meetingRaces.size(),
                boundedLimit,
                boundedOffset,
                resolvedSort,
                rows
        );
        compareRowsSummary.record(rows.size());
        cachePut(meetingComparisonCache, cacheKey, comparison);
        return comparison;
    }

    public RacePortalMeetingComparison compareMeeting(String meetingId, int limit, int offset, String sort) {
        return compareMeeting(meetingId, limit, offset, sort, false);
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

    private String templateMeeting(String template, String meetingId) {
        return template.replace("{meetingId}", URLEncoder.encode(meetingId, StandardCharsets.UTF_8));
    }

    private Optional<String> resolveRaceId(String meetingId, int raceNumber) {
        List<JsonNode> races = fetchMeetingRaces(httpClient, meetingId);
        return races.stream()
                .filter(node -> integer(node, "raceNumber") != null && integer(node, "raceNumber") == raceNumber)
                .map(node -> text(node, "raceId"))
                .filter(id -> id != null && !id.isBlank())
                .findFirst();
    }

    private List<JsonNode> fetchMeetingRaces(HttpClient client, String meetingId) {
        UpstreamResponse eventInfoMeeting = fetch(client, "event-info", templateMeeting(properties.getEventInfoMeetingRacesUrlTemplate(), meetingId));
        if (!eventInfoMeeting.available() || eventInfoMeeting.body() == null || !eventInfoMeeting.body().isArray()) {
            return List.of();
        }
        List<JsonNode> races = new ArrayList<>();
        for (JsonNode row : eventInfoMeeting.body()) {
            races.add(row);
        }
        return races;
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
                        scalarText(value)
                ));
            }
            entries = entries.stream()
                    .map(item -> new TopInvestedCandidate(item, decimal(item.estimatedDividend())))
                    .filter(candidate -> candidate.estimatedDividend() != null)
                    .sorted(Comparator.comparing(TopInvestedCandidate::estimatedDividend))
                    .limit(3)
                    .map(TopInvestedCandidate::selection)
                    .toList();
            result.put(poolType, entries);
        }
        return result;
    }

    private record TopInvestedCandidate(RacePortalSnapshot.TopInvestedSelection selection,
                                        BigDecimal estimatedDividend) {
    }

    private String minDividend(JsonNode dividends) {
        BigDecimal min = null;
        for (Map.Entry<String, JsonNode> entry : dividends.properties()) {
            BigDecimal value = decimal(scalarText(entry.getValue()));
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
                String rendered = scalarText(value);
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
        String upper = input.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "WIN" -> "WIN";
            case "PLA", "PLACE" -> "PLA";
            case "FCT", "FORECAST" -> "FCT";
            case "PFT", "PLACE_FORECAST" -> "PFT";
            default -> null;
        };
    }

    private RacePortalMeetingComparison.RaceComparisonRow buildComparisonRow(String raceId, Integer raceNumber) {
        if (raceId == null || raceId.isBlank()) {
            return null;
        }
        RacePortalSnapshot snapshot = snapshot(raceId);
        return new RacePortalMeetingComparison.RaceComparisonRow(
                raceId,
                raceNumber,
                snapshot.officialDividends(),
                snapshot.approximateDividends(),
                buildDeltas(snapshot.officialDividends(), snapshot.approximateDividends())
        );
    }

    private Map<String, String> buildDeltas(RacePortalSnapshot.OfficialDividendSnapshot official,
                                            RacePortalSnapshot.ApproxDividendSnapshot approximate) {
        Map<String, String> deltas = new LinkedHashMap<>();
        deltas.put("WIN", diff(official == null ? null : official.win(), approximate == null ? null : approximate.win()));
        deltas.put("PLA", diff(official == null ? null : official.pla(), approximate == null ? null : approximate.pla()));
        deltas.put("FCT", diff(official == null ? null : official.fct(), approximate == null ? null : approximate.fct()));
        deltas.put("PFT", diff(official == null ? null : official.pft(), approximate == null ? null : approximate.pft()));
        return deltas;
    }

    private String diff(String official, String approximate) {
        BigDecimal left = decimal(official);
        BigDecimal right = decimal(approximate);
        if (left == null || right == null) {
            return null;
        }
        return left.subtract(right).toPlainString();
    }

    private void recordFetchMetrics(String source, boolean available, Timer.Sample sample) {
        String outcome = available ? "up" : "down";
        meterRegistry.counter("zero.race.portal.source.fetch.total", "source", source, "outcome", outcome).increment();
        sample.stop(Timer.builder("zero.race.portal.source.fetch.latency")
                .tag("source", source)
                .tag("outcome", outcome)
                .register(meterRegistry));
    }

    private String normalizeSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return "raceNumber_desc";
        }
        String value = sort.trim();
        return switch (value) {
            case "raceNumber_asc", "raceNumber_desc" -> value;
            default -> "raceNumber_desc";
        };
    }

    private <T> T cacheGet(Map<String, CacheEntry<T>> cache, String key) {
        CacheEntry<T> entry = cache.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.createdAt().plus(properties.getCacheTtl()).isBefore(Instant.now())) {
            cache.remove(key);
            return null;
        }
        return entry.value();
    }

    private <T> void cachePut(Map<String, CacheEntry<T>> cache, String key, T value) {
        if (cache.size() >= Math.max(1, properties.getCacheMaxEntries())) {
            cache.clear();
        }
        cache.put(key, new CacheEntry<>(Instant.now(), value));
    }

    private boolean fileExists(String pathValue) {
        if (pathValue == null || pathValue.isBlank()) {
            return false;
        }
        try {
            return Files.exists(Path.of(pathValue));
        } catch (Exception ex) {
            return false;
        }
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
        return scalarText(value);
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

    private record CacheEntry<T>(Instant createdAt, T value) {
    }
}
