package com.zero.orchestrator.application.api.raceportal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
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
    public RacePortalSnapshot raceSnapshot(@PathVariable String raceId,
                                           @RequestParam(defaultValue = "false") boolean refresh) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            validateToken("raceId", raceId);
            RacePortalSnapshot snapshot = service.snapshot(raceId, refresh);
            recordEndpointMetrics("snapshot", "success", sample);
            return snapshot;
        } catch (ResponseStatusException ex) {
            recordEndpointMetrics("snapshot", "invalid", sample);
            throw ex;
        } catch (RuntimeException ex) {
            recordEndpointMetrics("snapshot", "failure", sample);
            throw ex;
        }
    }

    @GetMapping("/lookup")
    public ResponseEntity<RacePortalSnapshot> raceSnapshotByMeetingAndRaceNumber(@RequestParam String meetingId,
                                                                                  @RequestParam int raceNumber,
                                                                                  @RequestParam(defaultValue = "false") boolean refresh) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            validateToken("meetingId", meetingId);
            validateRaceNumber(raceNumber);
            ResponseEntity<RacePortalSnapshot> response = service.snapshotByMeetingAndRaceNumber(meetingId, raceNumber, refresh)
                    .map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.notFound().build());
            recordEndpointMetrics("lookup", response.getStatusCode().is2xxSuccessful() ? "success" : "not_found", sample);
            return response;
        } catch (ResponseStatusException ex) {
            recordEndpointMetrics("lookup", "invalid", sample);
            throw ex;
        } catch (RuntimeException ex) {
            recordEndpointMetrics("lookup", "failure", sample);
            throw ex;
        }
    }

    @GetMapping("/compare")
    public RacePortalMeetingComparison compareMeeting(@RequestParam String meetingId,
                                                      @RequestParam(defaultValue = "5") int limit,
                                                      @RequestParam(defaultValue = "0") int offset,
                                                      @RequestParam(defaultValue = "raceNumber_desc") String sort,
                                                      @RequestParam(defaultValue = "false") boolean refresh) {
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            validateToken("meetingId", meetingId);
            validateLimit(limit);
            validateOffset(offset);
            validateSort(sort);
            RacePortalMeetingComparison response = service.compareMeeting(meetingId, limit, offset, sort, refresh);
            recordEndpointMetrics("compare", "success", sample);
            return response;
        } catch (ResponseStatusException ex) {
            recordEndpointMetrics("compare", "invalid", sample);
            throw ex;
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

    private void validateToken(String name, String value) {
        String token = value == null ? "" : value.trim();
        if (token.isEmpty() || !token.matches("[A-Za-z0-9._:-]{1,120}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, name + " contains invalid characters");
        }
    }

    private void validateRaceNumber(int raceNumber) {
        if (raceNumber < 1 || raceNumber > 999) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "raceNumber must be in range 1..999");
        }
    }

    private void validateLimit(int limit) {
        if (limit < 1 || limit > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be in range 1..50");
        }
    }

    private void validateOffset(int offset) {
        if (offset < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "offset must be >= 0");
        }
    }

    private void validateSort(String sort) {
        if (!"raceNumber_desc".equals(sort) && !"raceNumber_asc".equals(sort)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sort must be raceNumber_desc or raceNumber_asc");
        }
    }
}
