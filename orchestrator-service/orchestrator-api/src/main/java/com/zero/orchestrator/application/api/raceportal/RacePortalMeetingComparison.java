package com.zero.orchestrator.application.api.raceportal;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record RacePortalMeetingComparison(
        Instant generatedAt,
        String meetingId,
        int totalRaces,
        int limit,
        int offset,
        String sort,
        List<RaceComparisonRow> rows
) {
    public record RaceComparisonRow(
            String raceId,
            Integer raceNumber,
            RacePortalSnapshot.OfficialDividendSnapshot officialDividends,
            RacePortalSnapshot.ApproxDividendSnapshot approximateDividends,
            Map<String, String> deltas
    ) {
    }
}
