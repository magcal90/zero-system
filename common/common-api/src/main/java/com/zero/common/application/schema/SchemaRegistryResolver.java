package com.zero.common.application.schema;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads JSON/YAML schema resources from the classpath for validation usage.
 */
public class SchemaRegistryResolver {

    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private String basePath = "/docs/schemas/";

    public void setBasePath(String basePath) {
        this.basePath = basePath.endsWith("/") ? basePath : basePath + "/";
    }

    public String load(String location) {
        return cache.computeIfAbsent(location, this::readResource);
    }

    private String readResource(String location) {
        String resource = location.startsWith("/") ? location : basePath + location;
        try (InputStream stream = getClass().getResourceAsStream(resource)) {
            if (stream == null) {
                throw new ContractViolationException("Schema not found: " + resource);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ContractViolationException("Failed to load schema: " + resource, e);
        }
    }
}
