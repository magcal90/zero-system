package com.zero.orchestrator.application.api.raceportal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;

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

    @GetMapping("/lookup")
    public ResponseEntity<RacePortalSnapshot> raceSnapshotByMeetingAndRaceNumber(@RequestParam String meetingId,
                                                                                  @RequestParam int raceNumber) {
        return service.snapshotByMeetingAndRaceNumber(meetingId, raceNumber)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/compare")
    public RacePortalMeetingComparison compareMeeting(@RequestParam String meetingId,
                                                      @RequestParam(defaultValue = "5") int limit) {
        return service.compareMeeting(meetingId, limit);
    }
}
