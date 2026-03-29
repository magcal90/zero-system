package com.zero.tests.contract;

import com.zero.platform.test.contract.ContractFixtureLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class ContractTestSupport {

    private static final Pattern MODULE_TAG = Pattern.compile("<module>([^<]+)</module>");

    private final ContractFixtureLoader fixtureLoader = new ContractFixtureLoader();
    private final Path repoRoot = Path.of("..", "..").toAbsolutePath().normalize();

    Path repoRoot() {
        return repoRoot;
    }

    Path eventCatalogPath() {
        return repoRoot.resolve("docs/contracts/events/event-catalog.yaml");
    }

    Path eventContractsDir() {
        return repoRoot.resolve("docs/contracts/events");
    }

    Path eventEnvelopeContractPath() {
        return eventContractsDir().resolve("event-envelope.yaml");
    }

    Map<String, Object> loadYaml(Path path) throws IOException {
        return fixtureLoader.loadYaml(path);
    }

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> loadCatalogContracts() throws IOException {
        return fixtureLoader.loadCatalogContracts(eventCatalogPath());
    }

    Set<Path> catalogContractPaths() throws IOException {
        return fixtureLoader.catalogContractPaths(eventCatalogPath());
    }

    List<String> rootModules() throws IOException {
        String pom = Files.readString(repoRoot.resolve("pom.xml"));
        Matcher matcher = MODULE_TAG.matcher(pom);
        java.util.ArrayList<String> modules = new java.util.ArrayList<>();
        while (matcher.find()) {
            modules.add(matcher.group(1).trim());
        }
        return modules;
    }

    boolean moduleHasRestController(String moduleName) throws IOException {
        Path modulePath = repoRoot.resolve(moduleName);
        if (!Files.exists(modulePath)) {
            return false;
        }
        try (var stream = Files.walk(modulePath)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> path.toString().contains("/src/main/java/"))
                    .anyMatch(path -> fileContains(path, "@RestController"));
        }
    }

    private boolean fileContains(Path path, String token) {
        try {
            return Files.readString(path).contains(token);
        } catch (IOException ex) {
            return false;
        }
    }
}
