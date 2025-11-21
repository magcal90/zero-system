package com.zero.wagering.application.web;

import com.zero.wagering.application.pool.PoolAvailabilityQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/wagering/pools")
public class PoolAvailabilityQueryController {

    private final PoolAvailabilityQueryService queryService;

    PoolAvailabilityQueryController(PoolAvailabilityQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/{poolId}/availability")
    ResponseEntity<PoolAvailabilityDto> getAvailability(@PathVariable String poolId) {
        return queryService.findByPoolId(poolId)
                .map(PoolAvailabilityDto::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/availability")
    List<PoolAvailabilityDto> listAvailability() {
        return queryService.findAll().stream()
                .map(PoolAvailabilityDto::from)
                .toList();
    }
}
