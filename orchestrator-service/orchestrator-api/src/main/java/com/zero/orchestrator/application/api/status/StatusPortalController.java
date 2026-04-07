package com.zero.orchestrator.application.api.status;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/status-portal")
public class StatusPortalController {

    private final StatusPortalService statusPortalService;

    public StatusPortalController(StatusPortalService statusPortalService) {
        this.statusPortalService = statusPortalService;
    }

    @GetMapping
    public StatusPortalSnapshot snapshot() {
        return statusPortalService.snapshot();
    }
}
