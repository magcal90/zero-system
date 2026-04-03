package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceContractDocumentationCoverageTest {

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void serviceModulesHaveOverviewDocumentation() throws Exception {
        List<String> serviceModules = support.rootModules().stream()
                .filter(module -> module.endsWith("-service"))
                .toList();
        assertThat(serviceModules.isEmpty()).as("no -service modules discovered from root pom").isFalse();

        Set<String> missingDocs = new LinkedHashSet<>();
        for (String module : serviceModules) {
            if (!Files.exists(serviceOverviewPath(module))) {
                missingDocs.add(module);
            }
        }

        assertThat(missingDocs.isEmpty()).as("missing docs/services/<module>/overview.md for service modules: " + missingDocs).isTrue();
    }

    @Test
    void catalogProducerAndConsumerServicesMapToKnownModulesAndServiceDocs() throws Exception {
        Set<String> knownServiceModules = support.rootModules().stream()
                .filter(module -> module.endsWith("-service"))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<Map<String, Object>> contracts = support.loadCatalogContracts();

        Set<String> referencedServices = new LinkedHashSet<>();
        for (Map<String, Object> contract : contracts) {
            referencedServices.add(asString(contract, "producer"));

            Object consumers = contract.get("consumers");
            assertThat(consumers).as("consumers must be present in each contract").isNotNull();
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

        assertThat(unknownModules.isEmpty()).as("event catalog references unknown service modules: " + unknownModules).isTrue();
        assertThat(missingDocs.isEmpty()).as("event catalog references services without docs/services/<module>/overview.md: " + missingDocs).isTrue();
    }

    @Test
    void serviceModulesWithRestControllersHaveOpenApiSpec() throws Exception {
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

        assertThat(missingOpenApi.isEmpty()).as("missing OpenAPI spec docs/specs/openapi/<module>.openapi.yaml for REST services: " + missingOpenApi).isTrue();
    }

    private Path serviceOverviewPath(String moduleName) {
        return support.repoRoot().resolve("docs/services").resolve(moduleName).resolve("overview.md");
    }

    private String asString(Map<String, Object> contract, String key) {
        Object value = contract.get(key);
        assertThat(value).as(() -> "contract entry missing required key: " + key).isNotNull();
        return String.valueOf(value);
    }
}
