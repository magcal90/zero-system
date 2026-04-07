package com.zero.eventinfo.application.api;

import com.zero.eventinfo.application.api.dto.RaceViewResponse;
import com.zero.eventinfo.application.query.RaceQueryService;
import com.zero.eventinfo.domain.model.RacePhase;
import com.zero.eventinfo.domain.model.RaceView;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(path = "/api/v1/event-info/races", version = "1.0")
public class RaceInfoController {

    private final RaceQueryService raceQueryService;

    public RaceInfoController(RaceQueryService raceQueryService) {
        this.raceQueryService = raceQueryService;
    }

    @GetMapping("/{raceId}")
    public RaceViewResponse getRace(@PathVariable UUID raceId) {
        RaceView raceView = raceQueryService.getRace(raceId);
        return RaceViewResponse.from(raceView);
    }

    @GetMapping
    public ResponseEntity<List<RaceViewResponse>> getUpcoming(
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(name = "meetingId", required = false) UUID meetingId,
            @RequestParam(name = "phase", required = false) RacePhase phase) {

        List<RaceView> races;
        if (meetingId != null) {
            races = raceQueryService.getByMeeting(meetingId);
        } else if (phase != null) {
            races = raceQueryService.getByPhase(phase);
        } else {
            OffsetDateTime fromTs = from != null ? from : OffsetDateTime.now().minusHours(12);
            OffsetDateTime toTs = to != null ? to : OffsetDateTime.now().plusDays(1);
            races = raceQueryService.getUpcoming(fromTs, toTs);
        }
        return ResponseEntity.ok(races.stream().map(RaceViewResponse::from).toList());
    }
}
