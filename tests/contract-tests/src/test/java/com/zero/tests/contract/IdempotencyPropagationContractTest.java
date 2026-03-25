package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IdempotencyPropagationContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void envelopeContractMarksCorrelationIdAsRequired() throws IOException {
        Map<String, Object> envelope = support.loadYaml(support.eventEnvelopeContractPath());
        @SuppressWarnings("unchecked")
        Map<String, Object> fields = (Map<String, Object>) envelope.get("fields");
        assertNotNull(fields, "event-envelope.yaml must define fields");
        @SuppressWarnings("unchecked")
        Map<String, Object> correlation = (Map<String, Object>) fields.get("correlationId");
        assertNotNull(correlation, "event-envelope.yaml must define fields.correlationId");
        assertEquals(Boolean.TRUE, correlation.get("required"),
                "fields.correlationId must be marked required=true in event envelope");
    }

    @Test
    void activeEventContractsDeclareIdempotencyKeys() throws IOException {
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

        assertTrue(missing.isEmpty(),
                "active event contracts missing idempotency.key: " + missing);
    }
}

