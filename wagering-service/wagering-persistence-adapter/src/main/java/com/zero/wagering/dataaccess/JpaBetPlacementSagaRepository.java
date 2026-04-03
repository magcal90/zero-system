package com.zero.wagering.dataaccess;

import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.BetPlacementSagaStatus;
import com.zero.wagering.domain.core.BetDescriptor;
import com.zero.wagering.domain.core.BetSelectionDescriptor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
class JpaBetPlacementSagaRepository implements BetPlacementSagaRepository {

    private final BetPlacementSagaJpaRepository sagaJpaRepository;

    JpaBetPlacementSagaRepository(BetPlacementSagaJpaRepository sagaJpaRepository) {
        this.sagaJpaRepository = sagaJpaRepository;
    }

    @Override
    public void save(BetPlacementSaga saga) {
        BetPlacementSagaEntity entity = toEntity(saga);
        sagaJpaRepository.save(entity);
    }

    @Override
    public Optional<BetPlacementSaga> findByRequestId(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            return Optional.empty();
        }
        return sagaJpaRepository.findById(requestId).map(this::toDomain);
    }

    @Override
    public Optional<BetPlacementSaga> findByTicketId(String ticketId) {
        if (ticketId == null || ticketId.isBlank()) {
            return Optional.empty();
        }
        return sagaJpaRepository.findByTicketId(ticketId).map(this::toDomain);
    }

    @Override
    public List<BetPlacementSaga> findStalePoolRequested(Instant cutoffInclusive, int limit) {
        if (cutoffInclusive == null || limit <= 0) {
            return List.of();
        }
        return sagaJpaRepository.findByStatusAndUpdatedAtLessThanEqualOrderByUpdatedAtAsc(
                        BetPlacementSagaStatus.POOL_REQUESTED.name(),
                        cutoffInclusive,
                        PageRequest.of(0, limit))
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private BetPlacementSagaEntity toEntity(BetPlacementSaga saga) {
        List<PersistedBetDescriptor> persistedDescriptors = saga.betDescriptors().stream()
                .map(this::toPersistedDescriptor)
                .collect(Collectors.toList());
        return new BetPlacementSagaEntity(
                saga.requestId(),
                saga.ticketId(),
                saga.correlationId(),
                saga.accountId(),
                saga.walletId(),
                saga.channel(),
                saga.currency(),
                saga.status().name(),
                saga.totalStake(),
                persistedDescriptors,
                saga.createdAt(),
                saga.updatedAt(),
                saga.walletDebitedAt(),
                saga.failureReason()
        );
    }

    private BetPlacementSaga toDomain(BetPlacementSagaEntity entity) {
        List<BetDescriptor> descriptors = entity.getBetDescriptors().stream()
                .map(this::toDescriptor)
                .collect(Collectors.toList());
        return new BetPlacementSaga(
                entity.getRequestId(),
                entity.getTicketId(),
                entity.getCorrelationId(),
                entity.getAccountId(),
                entity.getWalletId(),
                entity.getChannel(),
                entity.getCurrency(),
                descriptors,
                BetPlacementSagaStatus.valueOf(entity.getStatus()),
                entity.getTotalStake(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getWalletDebitedAt(),
                entity.getFailureReason()
        );
    }

    private PersistedBetDescriptor toPersistedDescriptor(BetDescriptor descriptor) {
        BetSelectionDescriptor selection = descriptor.selection();
        PersistedBetDescriptor.PersistedBetSelectionDescriptor persistedSelection =
                new PersistedBetDescriptor.PersistedBetSelectionDescriptor(
                        selection.poolType(),
                        selection.selectionFormat(),
                        selection.placeMasks(),
                        selection.lineCount(),
                        selection.metadata()
                );

        return new PersistedBetDescriptor(
                descriptor.betId(),
                descriptor.poolId(),
                descriptor.betUnit(),
                descriptor.baseStake(),
                descriptor.combinationsCount(),
                descriptor.totalStake(),
                persistedSelection
        );
    }

    private BetDescriptor toDescriptor(PersistedBetDescriptor descriptor) {
        PersistedBetDescriptor.PersistedBetSelectionDescriptor selection = descriptor.selection();
        BetSelectionDescriptor selectionDescriptor = new BetSelectionDescriptor(
                selection.poolType(),
                selection.selectionFormat(),
                selection.placeMasks(),
                selection.lineCount(),
                selection.metadata()
        );
        return new BetDescriptor(
                descriptor.betId(),
                descriptor.poolId(),
                descriptor.betUnit(),
                descriptor.baseStake(),
                descriptor.combinationsCount(),
                descriptor.totalStake(),
                selectionDescriptor
        );
    }
}
