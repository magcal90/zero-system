package com.zero.tests.contract;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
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

    Path protoEventsRoot() {
        return repoRoot.resolve("common-proto/src/main/proto/com/zero/events");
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

    Set<Path> catalogProtoPaths() throws IOException {
        Path catalogDir = eventCatalogPath().getParent();
        Set<Path> paths = new LinkedHashSet<>();
        for (Map<String, Object> contract : loadCatalogContracts()) {
            Object protoPath = contract.get("protoPath");
            if (protoPath == null) {
                continue;
            }
            paths.add(catalogDir.resolve(String.valueOf(protoPath)).normalize());
        }
        return paths;
    }

    Set<Path> discoverPublishableProtoPayloadFiles() throws IOException {
        Path root = protoEventsRoot();
        if (!Files.exists(root)) {
            return Set.of();
        }
        try (var stream = Files.walk(root)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".proto"))
                    .filter(path -> path.toString().contains("/v"))
                    .filter(path -> !path.getFileName().toString().equals("EventEnvelope.proto"))
                    .filter(path -> !path.getFileName().toString().equals("EventMetadata.proto"))
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
    }

    Set<Path> loadInternalProtoAllowList(String resourceName) throws IOException {
        InputStream stream = ContractTestSupport.class.getResourceAsStream(resourceName);
        if (stream == null) {
            throw new IOException("missing resource: " + resourceName);
        }

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            Set<Path> paths = new LinkedHashSet<>();
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                paths.add(repoRoot.resolve(trimmed).normalize());
            }
            return paths;
        }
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

    String protoText(Path protoPath) throws IOException {
        return Files.readString(protoPath);
    }

    private boolean fileContains(Path path, String token) {
        try {
            return Files.readString(path).contains(token);
        } catch (IOException ex) {
            return false;
        }
    }
}
