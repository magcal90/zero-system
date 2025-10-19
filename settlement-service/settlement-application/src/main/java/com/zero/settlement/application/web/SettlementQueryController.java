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
}
