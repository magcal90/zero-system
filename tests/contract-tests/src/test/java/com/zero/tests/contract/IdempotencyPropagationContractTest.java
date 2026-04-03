package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class IdempotencyPropagationContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void envelopeContractMarksCorrelationIdAsRequired() throws Exception {
        Map<String, Object> envelope = support.loadYaml(support.eventEnvelopeContractPath());
        @SuppressWarnings("unchecked")
        Map<String, Object> fields = (Map<String, Object>) envelope.get("fields");
        assertThat(fields).as("event-envelope.yaml must define fields").isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> correlation = (Map<String, Object>) fields.get("correlationId");
        assertThat(correlation).as("event-envelope.yaml must define fields.correlationId").isNotNull();
        assertThat(correlation.get("required")).as("fields.correlationId must be marked required=true in event envelope").isEqualTo(Boolean.TRUE);
    }

    @Test
    void activeEventContractsDeclareIdempotencyKeys() throws Exception {
        List<Map<String, Object>> contracts = support.loadCatalogContracts();
        Set<String> missing = new LinkedHashSet<>();

        for (Map<String, Object> contract : contracts) {
            String status = String.valueOf(contract.get("status"));
            if (!"active".equals(status)) {
                continue;
            }
            String contractFile = String.valueOf(contract.get("contractFile"));
            Path path = support.eventContractsDir().resolve(contractFile);
            Map<String, Object> contractSpec = support.loadYaml(path);
            @SuppressWarnings("unchecked")
            Map<String, Object> idempotency = (Map<String, Object>) contractSpec.get("idempotency");
            String key = idempotency == null ? null : String.valueOf(idempotency.get("key"));
            if (key == null || key.isBlank() || "null".equals(key)) {
                missing.add(contractFile);
            }
        }

        assertThat(missing.isEmpty()).as("active event contracts missing idempotency.key: " + missing).isTrue();
    }
}

