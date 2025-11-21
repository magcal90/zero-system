package com.zero.wagering.application.web;

import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringTicket;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/wagering")
class WageringTicketQueryController {

    private final TicketRepository ticketRepository;

    WageringTicketQueryController(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @GetMapping("/tickets/{ticketId}")
    ResponseEntity<TicketViewDto> getTicket(@PathVariable String ticketId) {
        return ticketRepository.findByTicketId(ticketId)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping(value = "/tickets", params = "requestId")
    ResponseEntity<TicketViewDto> getTicketByRequest(@RequestParam String requestId) {
        return ticketRepository.findByRequestId(requestId)
                .map(this::toResponse)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private TicketViewDto toResponse(WageringTicket ticket) {
        return TicketViewMapper.toView(ticket);
    }
}
