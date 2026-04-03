package com.zero.common.application.schema;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalises schema directory configuration for services.
 */
@ConfigurationProperties(prefix = "zero.schema")
public class SchemaRegistryProperties {

    private Path basePath = Path.of("docs/schemas");

    public Path getBasePath() {
        return basePath;
    }

    public void setBasePath(Path basePath) {
        this.basePath = basePath;
    }
}
