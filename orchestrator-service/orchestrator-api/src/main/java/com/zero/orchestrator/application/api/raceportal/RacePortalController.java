package com.zero.orchestrator.application.api.raceportal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

@RestController
@RequestMapping("/internal/race-portal")
public class RacePortalController {

    private final RacePortalService service;
    private final MeterRegistry meterRegistry;

    public RacePortalController(RacePortalService service, MeterRegistry meterRegistry) {
        this.service = service;
        this.meterRegistry = meterRegistry;
    }

    @GetMapping("/{raceId}")
    public RacePortalSnapshot raceSnapshot(@PathVariable String raceId) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            RacePortalSnapshot snapshot = service.snapshot(raceId);
            recordEndpointMetrics("snapshot", "success", sample);
            return snapshot;
        } catch (RuntimeException ex) {
            recordEndpointMetrics("snapshot", "failure", sample);
            throw ex;
        }
    }

    @GetMapping("/lookup")
    public ResponseEntity<RacePortalSnapshot> raceSnapshotByMeetingAndRaceNumber(@RequestParam String meetingId,
                                                                                  @RequestParam int raceNumber) {
        Timer.Sample sample = Timer.start(meterRegistry);
        ResponseEntity<RacePortalSnapshot> response = service.snapshotByMeetingAndRaceNumber(meetingId, raceNumber)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
        recordEndpointMetrics("lookup", response.getStatusCode().is2xxSuccessful() ? "success" : "not_found", sample);
        return response;
    }

    @GetMapping("/compare")
    public RacePortalMeetingComparison compareMeeting(@RequestParam String meetingId,
                                                      @RequestParam(defaultValue = "5") int limit,
                                                      @RequestParam(defaultValue = "0") int offset,
                                                      @RequestParam(defaultValue = "raceNumber_desc") String sort) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            RacePortalMeetingComparison response = service.compareMeeting(meetingId, limit, offset, sort);
            recordEndpointMetrics("compare", "success", sample);
            return response;
        } catch (RuntimeException ex) {
            recordEndpointMetrics("compare", "failure", sample);
            throw ex;
        }
    }

    private void recordEndpointMetrics(String endpoint, String outcome, Timer.Sample sample) {
        meterRegistry.counter("zero.race.portal.endpoint.requests.total", "endpoint", endpoint, "outcome", outcome).increment();
        sample.stop(Timer.builder("zero.race.portal.endpoint.latency")
                .tag("endpoint", endpoint)
                .tag("outcome", outcome)
                .register(meterRegistry));
    }
}
