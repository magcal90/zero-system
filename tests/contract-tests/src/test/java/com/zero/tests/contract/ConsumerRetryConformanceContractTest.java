package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConsumerRetryConformanceContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void retryConformanceScriptsAndPolicyDocsExist() throws Exception {
        Path retryScript = support.repoRoot().resolve("scripts/run_consumer_retry_conformance.sh");
        Path dlqScript = support.repoRoot().resolve("scripts/run_dlq_replay_certification.sh");
        Path adrPolicy = support.repoRoot().resolve("docs/adr/ADR-014-resilience-and-error-handling-strategy.md");

        List<Path> required = List.of(retryScript, dlqScript, adrPolicy);
        for (Path p : required) {
            assertThat(Files.exists(p)).as("missing required retry/DLQ conformance artifact: " + p).isTrue();
        }
    }
}

