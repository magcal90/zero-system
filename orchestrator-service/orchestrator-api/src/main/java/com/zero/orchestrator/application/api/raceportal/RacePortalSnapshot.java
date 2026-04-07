package com.zero.orchestrator.application.api.raceportal;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record RacePortalSnapshot(
        Instant generatedAt,
        String raceId,
        RaceResultSnapshot raceResult,
        OfficialDividendSnapshot officialDividends,
        ApproxDividendSnapshot approximateDividends,
        Map<String, List<TopInvestedSelection>> topInvestedSelections,
        SourceStatus sourceStatus
) {
    public record RaceResultSnapshot(
            String raceId,
            String meetingId,
            Integer raceNumber,
            String phase,
            String result,
            JsonNode raw
    ) {
    }

    public record ApproxDividendSnapshot(
            String win,
            String pla,
            String fct,
            String pft
    ) {
    }

    public record OfficialDividendSnapshot(
            String win,
            String pla,
            String fct,
            String pft
    ) {
    }

    public record TopInvestedSelection(
            String poolType,
            String selectionKey,
            String estimatedDividend
    ) {
    }

    public record SourceStatus(
            UpstreamSourceStatus eventInfo,
            UpstreamSourceStatus pool,
            UpstreamSourceStatus dividend,
            String note
    ) {
    }

    public record UpstreamSourceStatus(
            boolean available,
            Integer httpStatus,
            String error
    ) {
    }
}
