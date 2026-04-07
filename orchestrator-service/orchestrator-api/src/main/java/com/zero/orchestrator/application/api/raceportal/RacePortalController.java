package com.zero.orchestrator.application.api.raceportal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/race-portal")
public class RacePortalController {

    private final RacePortalService service;

    public RacePortalController(RacePortalService service) {
        this.service = service;
    }

    @GetMapping("/{raceId}")
    public RacePortalSnapshot raceSnapshot(@PathVariable String raceId) {
        return service.snapshot(raceId);
    }
}
