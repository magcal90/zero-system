package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceContractDocumentationCoverageTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void serviceModulesHaveOverviewDocumentation() throws IOException {
        List<String> serviceModules = support.rootModules().stream()
                .filter(module -> module.endsWith("-service"))
                .toList();
        assertTrue(!serviceModules.isEmpty(), "no -service modules discovered from root pom");

        Set<String> missingDocs = new LinkedHashSet<>();
        for (String module : serviceModules) {
            if (!Files.exists(serviceOverviewPath(module))) {
                missingDocs.add(module);
            }
        }

        assertTrue(missingDocs.isEmpty(),
                "missing docs/services/<module>/overview.md for service modules: " + missingDocs);
    }

    @Test
    void catalogProducerAndConsumerServicesMapToKnownModulesAndServiceDocs() throws IOException {
        Set<String> knownServiceModules = support.rootModules().stream()
                .filter(module -> module.endsWith("-service"))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<Map<String, Object>> contracts = support.loadCatalogContracts();

        Set<String> referencedServices = new LinkedHashSet<>();
        for (Map<String, Object> contract : contracts) {
            referencedServices.add(asString(contract, "producer"));

            Object consumers = contract.get("consumers");
            assertNotNull(consumers, "consumers must be present in each contract");
            if (consumers instanceof List<?> list) {
                for (Object consumer : list) {
                    referencedServices.add(String.valueOf(consumer));
                }
            }
        }

        Set<String> unknownModules = new LinkedHashSet<>();
        Set<String> missingDocs = new LinkedHashSet<>();
        for (String service : referencedServices) {
            if (!knownServiceModules.contains(service)) {
                unknownModules.add(service);
                continue;
            }
            if (!Files.exists(serviceOverviewPath(service))) {
                missingDocs.add(service);
            }
        }

        assertTrue(unknownModules.isEmpty(),
                "event catalog references unknown service modules: " + unknownModules);
        assertTrue(missingDocs.isEmpty(),
                "event catalog references services without docs/services/<module>/overview.md: " + missingDocs);
    }

    @Test
    void serviceModulesWithRestControllersHaveOpenApiSpec() throws IOException {
        List<String> serviceModules = support.rootModules().stream()
                .filter(module -> module.endsWith("-service"))
                .toList();

        Set<String> missingOpenApi = new LinkedHashSet<>();
        for (String module : serviceModules) {
            if (!support.moduleHasRestController(module)) {
                continue;
            }
            Path openApiSpec = support.repoRoot().resolve("docs/specs/openapi/" + module + ".openapi.yaml");
            if (!Files.exists(openApiSpec)) {
                missingOpenApi.add(module);
            }
        }

        assertTrue(missingOpenApi.isEmpty(),
                "missing OpenAPI spec docs/specs/openapi/<module>.openapi.yaml for REST services: " + missingOpenApi);
    }

    private Path serviceOverviewPath(String moduleName) {
        return support.repoRoot().resolve("docs/services").resolve(moduleName).resolve("overview.md");
    }

    private String asString(Map<String, Object> contract, String key) {
        Object value = contract.get(key);
        assertNotNull(value, () -> "contract entry missing required key: " + key);
        return String.valueOf(value);
    }
}
