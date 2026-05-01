package com.zero.settlement.application.web;

import com.zero.settlement.application.query.SettlementQueryService;
import com.zero.settlement.application.query.SettlementView;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settlements")
public class SettlementQueryController {

    private final SettlementQueryService queryService;

    public SettlementQueryController(SettlementQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/pools/{poolId}")
    public ResponseEntity<SettlementView> getLatestByPool(@PathVariable String poolId) {
        return ResponseEntity.ok(queryService.getByPoolId(poolId));
    }

    @GetMapping("/{settlementId}")
    public ResponseEntity<SettlementView> getBySettlement(@PathVariable String settlementId) {
        return ResponseEntity.ok(queryService.getBySettlementId(settlementId));
    }

    @GetMapping("/bets/{betId}")
    public ResponseEntity<SettlementView> getByBetId(@PathVariable String betId) {
        return ResponseEntity.ok(queryService.getByBetId(betId));
    }

    @GetMapping("/tickets/{ticketId}")
    public ResponseEntity<SettlementView> getByTicketId(@PathVariable String ticketId) {
        return ResponseEntity.ok(queryService.getByTicketId(ticketId));
    }

    @GetMapping("/correlations/{correlationId}")
    public ResponseEntity<SettlementView> getByCorrelationId(@PathVariable String correlationId) {
        return ResponseEntity.ok(queryService.getByCorrelationId(correlationId));
    }

    @GetMapping("/requests/{requestId}")
    public ResponseEntity<SettlementView> getByRequestId(@PathVariable String requestId) {
        return ResponseEntity.ok(queryService.getByRequestId(requestId));
    }
}
