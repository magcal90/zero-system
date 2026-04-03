package com.zero.orchestrator.application;

@Deprecated(since = "SB4-UP", forRemoval = false)
public class OrchestratorServiceApplication {

    public static void main(String[] args) {
        throw new IllegalStateException("Use orchestrator-service/orchestrator-boot module entrypoint instead of orchestrator-api.");
    }
}
