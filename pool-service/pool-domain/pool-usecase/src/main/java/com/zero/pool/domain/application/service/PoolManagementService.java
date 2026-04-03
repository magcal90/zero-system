package com.zero.pool.domain.application.service;

import com.zero.common.domain.bets.BetPoolType;
import com.zero.pool.domain.core.PoolDefinition;
import com.zero.pool.domain.core.PoolStatus;

import java.math.BigDecimal;
import java.util.Objects;

public class PoolManagementService {

    private final PoolDefinitionRepository definitionRepository;

    public PoolManagementService(PoolDefinitionRepository definitionRepository) {
        this.definitionRepository = Objects.requireNonNull(definitionRepository, "definitionRepository");
    }

    public PoolDefinition create(CreatePoolCommand command) {
        Objects.requireNonNull(command, "command");
        PoolDefinition definition = PoolDefinition.create(
                command.poolId(),
                command.raceId(),
                command.poolType(),
                command.commissionRate(),
                command.minimumStake(),
                command.currency()
        );
        definitionRepository.save(definition);
        return definition;
    }

    public PoolDefinition activate(String poolId) {
        PoolDefinition definition = definitionRepository.findByPoolId(poolId)
                .orElseThrow(() -> new IllegalArgumentException("Pool not found: " + poolId));
        definition.activate();
        definitionRepository.save(definition);
        return definition;
    }

    public PoolDefinition transition(String poolId, PoolStatus status) {
        PoolDefinition definition = definitionRepository.findByPoolId(poolId)
                .orElseThrow(() -> new IllegalArgumentException("Pool not found: " + poolId));
        switch (status) {
            case ACTIVE -> definition.activate();
            case LOCKED -> definition.lock();
            case CANCELLED -> definition.cancel();
            case RESULTED -> definition.markResulted();
            case DRAFT -> { /* no-op */ }
        }
        definitionRepository.save(definition);
        return definition;
    }

    public PoolDefinition updateCommission(String poolId, BigDecimal commissionRate) {
        PoolDefinition definition = definitionRepository.findByPoolId(poolId)
                .orElseThrow(() -> new IllegalArgumentException("Pool not found: " + poolId));
        definition.updateCommission(commissionRate);
        definitionRepository.save(definition);
        return definition;
    }

    public record CreatePoolCommand(String poolId,
                                    String raceId,
                                    BetPoolType poolType,
                                    BigDecimal commissionRate,
                                    BigDecimal minimumStake,
                                    String currency) {
        public CreatePoolCommand {
            Objects.requireNonNull(poolId, "poolId");
            Objects.requireNonNull(raceId, "raceId");
            Objects.requireNonNull(poolType, "poolType");
        }
    }
}
