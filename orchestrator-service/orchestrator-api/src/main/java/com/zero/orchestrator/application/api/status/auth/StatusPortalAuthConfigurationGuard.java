package com.zero.orchestrator.application.api.status.auth;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class StatusPortalAuthConfigurationGuard {

    private static final Logger log = LoggerFactory.getLogger(StatusPortalAuthConfigurationGuard.class);

    private final StatusPortalAuthProperties properties;

    public StatusPortalAuthConfigurationGuard(StatusPortalAuthProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void validate() {
        if (!properties.isEnabled()) {
            log.warn("status-portal auth is disabled; do not expose /internal/status-portal* outside trusted networks");
            return;
        }
        if (isBlank(properties.getUsername()) || isBlank(properties.getPassword())) {
            throw new IllegalStateException(
                    "status-portal auth is enabled but username/password are not configured. " +
                            "Set STATUS_PORTAL_AUTH_USERNAME and STATUS_PORTAL_AUTH_PASSWORD."
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
