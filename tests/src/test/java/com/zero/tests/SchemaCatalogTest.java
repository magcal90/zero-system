package com.zero.tests;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Contract test that ensures every JSON/YAML document under docs/schemas can be
 * deserialised, preventing malformed specifications from entering the build pipeline.
 */
class SchemaCatalogTest {

    private final ObjectMapper jsonMapper = new ObjectMapper();
    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    @Test
    void schemasAreWellFormed() throws IOException {
        Path schemasRoot = Path.of("..", "docs", "schemas").toAbsolutePath().normalize();
        Files.walk(schemasRoot)
                .filter(Files::isRegularFile)
                .forEach(path -> {
                    try {
                        Map<?, ?> document = parse(path);
                        assertNotNull(document, "Schema should parse: " + path);
                        assertFalse(document.isEmpty(), "Schema must not be empty: " + path);
                    } catch (IOException e) {
                        throw new AssertionError("Failed to parse schema: " + path, e);
                    }
                });
    }

    private Map<?, ?> parse(Path path) throws IOException {
        if (path.toString().endsWith(".json")) {
            return jsonMapper.readValue(Files.readAllBytes(path), Map.class);
        }
        if (path.toString().endsWith(".yaml") || path.toString().endsWith(".yml")) {
            return yamlMapper.readValue(Files.readAllBytes(path), Map.class);
        }
        throw new IllegalArgumentException("Unsupported schema format: " + path);
    }
}