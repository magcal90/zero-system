package com.zero.platform.test.contract;

import tools.jackson.core.type.TypeReference;
import tools.jackson.dataformat.yaml.YAMLMapper; // Use format-specific mapper

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ContractFixtureLoader {

    // Jackson 3: Mappers are immutable; use the Builder pattern.
    // YamlMapper is now the standard for YAML instead of generic ObjectMapper.
    private final YAMLMapper yamlMapper = YAMLMapper.builder().build();

    public Map<String, Object> loadYaml(Path path) throws IOException {
        // Modern Java practice: Use Files.newInputStream instead of path.toFile()
        try (InputStream inputStream = Files.newInputStream(path)) {
            return yamlMapper.readValue(inputStream, new TypeReference<>() { });
        }
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> loadCatalogContracts(Path eventCatalogPath) throws IOException {
        Map<String, Object> catalog = loadYaml(eventCatalogPath);
        // Safety: Use getOrDefault to avoid NullPointerException in the subsequent loop
        return (List<Map<String, Object>>) catalog.getOrDefault("contracts", List.of());
    }

    public Set<Path> catalogContractPaths(Path eventCatalogPath) throws IOException {
        Path catalogDir = eventCatalogPath.getParent();
        Set<Path> paths = new LinkedHashSet<>();

        for (Map<String, Object> contract : loadCatalogContracts(eventCatalogPath)) {
            Object contractFile = contract.get("contractFile");
            if (contractFile instanceof String fileStr) { // Modern Java pattern matching
                paths.add(catalogDir.resolve(fileStr).normalize());
            }
        }
        return paths;
    }
}
