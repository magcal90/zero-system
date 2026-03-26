package com.zero.orchestrator.application.api.dto;

import java.time.Instant;

public record WorkflowActionRequest(String reason, Instant occurredAt) {
}

