package com.zero.tests.contract;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiImplementationParityTest {

    private static final Pattern CLASS_REQUEST_MAPPING =
            Pattern.compile("@RequestMapping\\s*\\(([^)]*)\\)\\s*(?:public\\s+)?class\\s+");
    private static final Pattern METHOD_MAPPING =
            Pattern.compile("@(Get|Post|Put|Patch|Delete|Request)Mapping\\s*(?:\\(([^)]*)\\))?");
    private static final Pattern HTTP_METHOD_IN_REQUEST_MAPPING =
            Pattern.compile("RequestMethod\\.(GET|POST|PUT|PATCH|DELETE)");
    private static final Pattern STRING_LITERAL =
            Pattern.compile("\"([^\"]+)\"");

    private final ContractTestSupport support = new ContractTestSupport();

    @Test
    void documentedOpenApiCoversImplementedRestEndpoints() throws IOException {
        List<String> serviceModules = support.rootModules().stream()
                .filter(module -> module.endsWith("-service"))
                .toList();

        Map<String, Set<String>> undocumentedByModule = new LinkedHashMap<>();

        for (String module : serviceModules) {
            if (!support.moduleHasRestController(module)) {
                continue;
            }

            Path openApiPath = support.repoRoot().resolve("docs/specs/openapi/" + module + ".openapi.yaml");
            if (!Files.exists(openApiPath)) {
                continue;
            }

            Set<String> implementedEndpoints = extractImplementedEndpoints(support.repoRoot().resolve(module));
            Set<String> documentedEndpoints = extractDocumentedEndpoints(openApiPath);

            Set<String> undocumented = new LinkedHashSet<>(implementedEndpoints);
            undocumented.removeAll(documentedEndpoints);
            if (!undocumented.isEmpty()) {
                undocumentedByModule.put(module, undocumented);
            }
        }

        assertTrue(undocumentedByModule.isEmpty(),
                "implemented REST endpoints missing from OpenAPI spec: " + undocumentedByModule);
    }

    private Set<String> extractImplementedEndpoints(Path moduleRoot) throws IOException {
        Set<String> endpoints = new LinkedHashSet<>();
        try (Stream<Path> paths = Files.walk(moduleRoot)) {
            for (Path file : paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> path.toString().contains("/src/main/java/"))
                    .toList()) {
                String content = Files.readString(file);
                if (!content.contains("@RestController")) {
                    continue;
                }
                String classBasePath = extractClassBasePath(content);
                for (Mapping mapping : extractMethodMappings(content)) {
                    for (String httpMethod : mapping.httpMethods()) {
                        String resolvedPath = normalizePath(classBasePath + "/" + mapping.path());
                        endpoints.add(httpMethod + " " + resolvedPath);
                    }
                }
            }
        }
        return endpoints;
    }

    @SuppressWarnings("unchecked")
    private Set<String> extractDocumentedEndpoints(Path openApiPath) throws IOException {
        Map<String, Object> yaml = support.loadYaml(openApiPath);
        Object pathsObj = yaml.get("paths");
        Set<String> endpoints = new LinkedHashSet<>();
        if (!(pathsObj instanceof Map<?, ?> paths)) {
            return endpoints;
        }
        for (Map.Entry<?, ?> entry : paths.entrySet()) {
            String route = normalizePath(String.valueOf(entry.getKey()));
            if (!(entry.getValue() instanceof Map<?, ?> operations)) {
                continue;
            }
            for (Object key : operations.keySet()) {
                String method = String.valueOf(key).toUpperCase(Locale.ROOT);
                if (Set.of("GET", "POST", "PUT", "PATCH", "DELETE").contains(method)) {
                    endpoints.add(method + " " + route);
                }
            }
        }
        return endpoints;
    }

    private String extractClassBasePath(String content) {
        Matcher matcher = CLASS_REQUEST_MAPPING.matcher(content);
        if (!matcher.find()) {
            return "";
        }
        return extractPathFromAnnotationArgs(matcher.group(1));
    }

    private List<Mapping> extractMethodMappings(String content) {
        List<Mapping> mappings = new ArrayList<>();
        List<Mapping> pending = new ArrayList<>();
        String[] lines = content.split("\\R");

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            Mapping annotationMapping = parseMappingAnnotation(trimmed);
            if (annotationMapping != null) {
                pending.add(annotationMapping);
                continue;
            }

            if (trimmed.contains(" class ") || trimmed.startsWith("class ")) {
                pending.clear();
                continue;
            }

            if (isMethodSignature(trimmed)) {
                mappings.addAll(pending);
                pending.clear();
                continue;
            }

            if (!trimmed.startsWith("@")) {
                pending.clear();
            }
        }
        return mappings;
    }

    private Mapping parseMappingAnnotation(String line) {
        Matcher matcher = METHOD_MAPPING.matcher(line);
        if (!matcher.find()) {
            return null;
        }
        String mappingType = matcher.group(1);
        String args = matcher.group(2);
        return toMapping(mappingType, args);
    }

    private boolean isMethodSignature(String line) {
        return (line.startsWith("public ")
                || line.startsWith("protected ")
                || line.startsWith("private ")
                || line.startsWith("default ")
                || line.startsWith("ResponseEntity")
                || line.startsWith("List<")
                || line.startsWith("Page<"))
                && line.contains("(")
                && line.contains(")")
                && !line.contains(" class ");
    }

    private Mapping toMapping(String mappingType, String args) {
        String upper = mappingType.toUpperCase(Locale.ROOT);
        if (!"REQUEST".equals(upper)) {
            String method = upper;
            String path = extractPathFromAnnotationArgs(args);
            return new Mapping(path, List.of(method));
        }

        List<String> methods = new ArrayList<>();
        if (args != null) {
            Matcher methodMatcher = HTTP_METHOD_IN_REQUEST_MAPPING.matcher(args);
            while (methodMatcher.find()) {
                methods.add(methodMatcher.group(1).toUpperCase(Locale.ROOT));
            }
        }
        if (methods.isEmpty()) {
            methods = List.of("GET", "POST", "PUT", "PATCH", "DELETE");
        }
        String path = extractPathFromAnnotationArgs(args);
        return new Mapping(path, methods);
    }

    private String extractPathFromAnnotationArgs(String args) {
        if (args == null || args.isBlank()) {
            return "";
        }

        Matcher namedMatcher = Pattern.compile("(?:value|path)\\s*=\\s*\"([^\"]*)\"").matcher(args);
        if (namedMatcher.find()) {
            return namedMatcher.group(1);
        }

        Matcher firstString = STRING_LITERAL.matcher(args);
        if (firstString.find()) {
            return firstString.group(1);
        }
        return "";
    }

    private String normalizePath(String path) {
        String value = path == null ? "" : path.trim();
        if (value.isEmpty()) {
            return "/";
        }
        if (!value.startsWith("/")) {
            value = "/" + value;
        }
        value = value.replaceAll("/+", "/");
        if (value.length() > 1 && value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private record Mapping(String path, List<String> httpMethods) {
    }
}
