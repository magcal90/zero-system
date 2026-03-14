package com.zero.tests.contract;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

final class ContractTestSupport {

    private static final Pattern MODULE_TAG = Pattern.compile("<module>([^<]+)</module>");

    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());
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
        return yamlMapper.readValue(path.toFile(), new TypeReference<>() {
        });
    }

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> loadCatalogContracts() throws IOException {
        Map<String, Object> catalog = loadYaml(eventCatalogPath());
        return (List<Map<String, Object>>) catalog.get("contracts");
    }

    Set<Path> catalogContractPaths() throws IOException {
        Path catalogDir = eventCatalogPath().getParent();
        Set<Path> paths = new LinkedHashSet<>();
        for (Map<String, Object> contract : loadCatalogContracts()) {
            Object contractFile = contract.get("contractFile");
            if (contractFile == null) {
                continue;
            }
            paths.add(catalogDir.resolve(String.valueOf(contractFile)).normalize());
        }
        return paths;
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
