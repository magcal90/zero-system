package com.zero.orchestrator.application.api.status;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;

public record StatusPortalSnapshot(
        Instant generatedAt,
        String overallStatus,
        List<ServiceHealthSnapshot> services,
        GateSummarySnapshot readinessGate,
        AlertSnapshot alerts,
        List<IncidentSnapshot> incidents
) {
    public record ServiceHealthSnapshot(
            String service,
            String url,
            String availability,
            Integer httpStatus,
            String healthStatus,
            Long durationMs,
            String error
    ) {
    }

    public record GateSummarySnapshot(
            String sourcePath,
            boolean available,
            String status,
            String mode,
            Integer failedCount,
            String failedPhase,
            JsonNode raw,
            String error
    ) {
    }

    public record AlertSnapshot(
            boolean enabled,
            boolean available,
            Integer firingCount,
            Integer totalCount,
            String error
    ) {
    }

    public record IncidentSnapshot(
            String file,
            String generatedAt,
            String status,
            String mode,
            Integer failedCount,
            String failedPhase
    ) {
    }
}
