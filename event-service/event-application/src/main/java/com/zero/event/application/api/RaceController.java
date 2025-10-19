package com.zero.event.application.api;

import com.zero.event.application.api.dto.CancelRaceRequest;
import com.zero.event.application.api.dto.CloseRaceRequest;
import com.zero.event.application.api.dto.CreateRaceRequest;
import com.zero.event.application.api.dto.OpenRaceRequest;
import com.zero.event.application.api.dto.PublishRaceResultRequest;
import com.zero.event.application.api.dto.RaceResponse;
import com.zero.event.application.service.RaceLifecycleService;
import com.zero.event.domain.model.Race;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/races")
public class RaceController {

    private final RaceLifecycleService raceLifecycleService;

    public RaceController(RaceLifecycleService raceLifecycleService) {
        this.raceLifecycleService = raceLifecycleService;
    }

    @PostMapping
    public ResponseEntity<RaceResponse> createRace(@Valid @RequestBody CreateRaceRequest request) {
        Race race = raceLifecycleService.createRace(request.toCommand());
        return ResponseEntity.status(HttpStatus.CREATED).body(RaceResponse.from(race));
    }

    @GetMapping("/{raceId}")
    public RaceResponse getRace(@PathVariable UUID raceId) {
        Race race = raceLifecycleService.getRace(raceId);
        return RaceResponse.from(race);
    }

    @PostMapping("/{raceId}/open")
    public RaceResponse openRace(@PathVariable UUID raceId,
                                 @Valid @RequestBody OpenRaceRequest request) {
        Race race = raceLifecycleService.openRace(request.toCommand(raceId));
        return RaceResponse.from(race);
    }

    @PostMapping("/{raceId}/close")
    public RaceResponse closeRace(@PathVariable UUID raceId,
                                  @Valid @RequestBody CloseRaceRequest request) {
        Race race = raceLifecycleService.closeRace(request.toCommand(raceId));
        return RaceResponse.from(race);
    }

    @PostMapping("/{raceId}/result")
    public RaceResponse publishResult(@PathVariable UUID raceId,
                                      @Valid @RequestBody PublishRaceResultRequest request) {
        Race race = raceLifecycleService.publishResult(request.toCommand(raceId));
        return RaceResponse.from(race);
    }

    @PostMapping("/{raceId}/cancel")
    public RaceResponse cancelRace(@PathVariable UUID raceId,
                                   @Valid @RequestBody CancelRaceRequest request) {
        Race race = raceLifecycleService.cancelRace(request.toCommand(raceId));
        return RaceResponse.from(race);
    }
}
