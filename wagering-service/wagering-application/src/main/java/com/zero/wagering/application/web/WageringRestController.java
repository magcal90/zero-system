package com.zero.wagering.application.web;

import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.PlaceBetCommand;
import com.zero.wagering.domain.application.service.PlaceBetResult;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wagering")
public class WageringRestController {

    private final PlaceBetApplicationService placeBetApplicationService;

    public WageringRestController(PlaceBetApplicationService placeBetApplicationService) {
        this.placeBetApplicationService = placeBetApplicationService;
    }

    @PostMapping("/tickets")
    public ResponseEntity<PlaceBetResponseDto> placeBet(@RequestBody @Valid PlaceBetRequestDto requestDto) {
        PlaceBetCommand command = PlaceBetDtoMapper.toCommand(requestDto);
        PlaceBetResult result = placeBetApplicationService.placeBet(command);
        PlaceBetResponseDto response = PlaceBetDtoMapper.toResponse(result);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
