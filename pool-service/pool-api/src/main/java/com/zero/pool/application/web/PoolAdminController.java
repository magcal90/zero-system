package com.zero.pool.application.web;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.pool.domain.application.service.PoolManagementService;
import com.zero.pool.domain.application.service.PoolManagementService.CreatePoolCommand;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/pools")
class PoolAdminController {

    private final PoolManagementService managementService;

    PoolAdminController(PoolManagementService managementService) {
        this.managementService = managementService;
    }

    @PostMapping
    ResponseEntity<PoolSummaryResponse> create(@Valid @RequestBody CreatePoolRequest request) {
        PoolDefinition definition = managementService.create(request.toCommand());
        PoolSummaryResponse response = PoolSummaryResponse.from(definition);
        return ResponseEntity.status(201).body(response);
    }

    @PatchMapping("/{poolId}/status")
    ResponseEntity<PoolSummaryResponse> updateStatus(@PathVariable String poolId,
                                                      @Valid @RequestBody UpdatePoolStatusRequest request) {
        PoolDefinition definition = managementService.transition(poolId, request.status());
        return ResponseEntity.ok(PoolSummaryResponse.from(definition));
    }

    @PatchMapping("/{poolId}/commission")
    ResponseEntity<PoolSummaryResponse> updateCommission(@PathVariable String poolId,
                                                         @Valid @RequestBody UpdateCommissionRequest request) {
        PoolDefinition definition = managementService.updateCommission(poolId, request.commissionRate());
        return ResponseEntity.ok(PoolSummaryResponse.from(definition));
    }

    record CreatePoolRequest(@NotBlank String poolId,
                             @NotBlank String raceId,
                             @NotBlank String poolType,
                             @NotNull @DecimalMin("0.0") BigDecimal commissionRate,
                             @NotNull @DecimalMin("0.0") BigDecimal minimumStake,
                             @NotBlank String currency) {

        CreatePoolCommand toCommand() {
            return new CreatePoolCommand(
                    poolId,
                    raceId,
                    BetPoolType.valueOf(poolType.toUpperCase(Locale.ROOT)),
                    commissionRate,
                    minimumStake,
                    currency
            );
        }
    }

    record UpdatePoolStatusRequest(@NotNull PoolStatus status) {
    }

    record UpdateCommissionRequest(@NotNull @DecimalMin("0.0") BigDecimal commissionRate) {
    }
}
