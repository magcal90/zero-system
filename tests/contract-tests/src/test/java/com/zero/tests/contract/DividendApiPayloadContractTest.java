package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DividendApiPayloadContractTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @SuppressWarnings("unchecked")
    @Test
    void dividendRaceEndpointAndSchemaRemainBackwardCompatible() throws Exception {
        Path specPath = support.repoRoot().resolve("docs/specs/openapi/zero-system.openapi.yaml");
        Map<String, Object> spec = support.loadYaml(specPath);

        Map<String, Object> paths = (Map<String, Object>) spec.get("paths");
        assertThat(paths).isNotNull();
        Map<String, Object> raceEndpoint = (Map<String, Object>) paths.get("/api/v1/dividends/races/{raceId}");
        assertThat(raceEndpoint).as("dividend race endpoint must exist").isNotNull();
        assertThat(raceEndpoint.containsKey("get")).isTrue();

        Map<String, Object> components = (Map<String, Object>) spec.get("components");
        Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
        Map<String, Object> raceResponse = (Map<String, Object>) schemas.get("RaceDividendResponse");
        assertThat(raceResponse).isNotNull();

        List<String> requiredRaceFields = (List<String>) raceResponse.get("required");
        assertThat(requiredRaceFields).containsExactlyInAnyOrder("raceId", "dividendsByType", "declarations");

        Map<String, Object> declaration = (Map<String, Object>) schemas.get("DividendDeclarationResponse");
        assertThat(declaration).isNotNull();
        List<String> requiredDeclarationFields = (List<String>) declaration.get("required");
        assertThat(requiredDeclarationFields).containsExactlyInAnyOrder("poolId", "raceId");

        Map<String, Object> declarationProps = (Map<String, Object>) declaration.get("properties");
        assertThat(declarationProps).containsKeys(
                "poolType",
                "declaredAt",
                "dividends",
                "carryForwardAmount",
                "poolOutcome",
                "resultRows",
                "ruleVersion",
                "roundingMode",
                "currency"
        );
        assertThat(schemas).containsKey("DividendResultRowResponse");
    }
}
