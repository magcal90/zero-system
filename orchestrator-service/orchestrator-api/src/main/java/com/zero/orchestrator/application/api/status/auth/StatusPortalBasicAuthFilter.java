package com.zero.orchestrator.application.api.status.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class StatusPortalBasicAuthFilter extends OncePerRequestFilter {

    private static final String STATUS_PORTAL_PREFIX = "/internal/status-portal";
    private static final String RACE_PORTAL_PREFIX = "/internal/race-portal";
    private static final String BASIC_PREFIX = "Basic ";

    private final StatusPortalAuthProperties properties;

    public StatusPortalBasicAuthFilter(StatusPortalAuthProperties properties) {
        this.properties = properties;
    }

    @Override
    @SuppressWarnings("NullableProblems")
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith(STATUS_PORTAL_PREFIX) && !path.startsWith(RACE_PORTAL_PREFIX);
    }

    @Override
    @SuppressWarnings("NullableProblems")
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!properties.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith(BASIC_PREFIX)) {
            reject(response);
            return;
        }

        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(authorization.substring(BASIC_PREFIX.length())), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            reject(response);
            return;
        }

        int delimiterIndex = decoded.indexOf(':');
        if (delimiterIndex < 0) {
            reject(response);
            return;
        }

        String username = decoded.substring(0, delimiterIndex);
        String password = decoded.substring(delimiterIndex + 1);

        if (!properties.getUsername().equals(username) || !properties.getPassword().equals(password)) {
            reject(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"status-portal\"");
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Status portal authentication required");
    }
}
