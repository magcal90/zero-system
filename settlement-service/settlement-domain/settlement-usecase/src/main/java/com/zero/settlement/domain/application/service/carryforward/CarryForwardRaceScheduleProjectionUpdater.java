package com.zero.settlement.domain.application.service.carryforward;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Set;

@Service
public class CarryForwardRaceScheduleProjectionUpdater {

    private final CarryForwardRaceScheduleProjectionRepository repository;
    private final PendingCarryForwardPoolEventRepository pendingPoolEventRepository;

    public CarryForwardRaceScheduleProjectionUpdater(CarryForwardRaceScheduleProjectionRepository repository,
                                                     PendingCarryForwardPoolEventRepository pendingPoolEventRepository) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.pendingPoolEventRepository = Objects.requireNonNull(pendingPoolEventRepository, "pendingPoolEventRepository");
    }

    @Transactional
    public void upsertRace(CarryForwardRaceScheduleUpdateCommand command) {
        Objects.requireNonNull(command, "command");
        CarryForwardRaceScheduleProjection projection = repository.findByRaceId(command.raceId())
                .map(existing -> updateRaceFacts(existing, command))
                .orElseGet(() -> new CarryForwardRaceScheduleProjection(
                        command.raceId(),
                        command.meetingId(),
                        command.meetingCode(),
                        command.zone(),
                        command.raceNumber(),
                        command.scheduledStartTime(),
                        command.raceStatus(),
                        Set.of(),
                        Set.of(),
                        command.sourceUpdatedAt(),
                        null,
                        command.sourceUpdatedAt()
                ));
        CarryForwardRaceScheduleProjection merged = applyPendingPoolEvents(projection);
        repository.save(merged);
    }

    private CarryForwardRaceScheduleProjection updateRaceFacts(CarryForwardRaceScheduleProjection existing,
                                                              CarryForwardRaceScheduleUpdateCommand command) {
        if (isRaceFactStale(command.sourceUpdatedAt(), existing)) {
            return existing;
        }
        return existing.withRaceFacts(
                command.meetingId(),
                command.meetingCode(),
                command.zone(),
                command.raceNumber(),
                command.scheduledStartTime(),
                command.raceStatus(),
                command.sourceUpdatedAt()
        );
    }

    private CarryForwardRaceScheduleProjection applyPendingPoolEvents(CarryForwardRaceScheduleProjection projection) {
        CarryForwardRaceScheduleProjection updated = projection;
        for (PendingCarryForwardPoolEvent pending : pendingPoolEventRepository.findByRaceId(projection.raceId())) {
            updated = applyPoolEvent(updated, pending.poolType(), pending.availability(), pending.sourceOccurredAt());
            pendingPoolEventRepository.deleteByRaceIdAndPoolType(pending.raceId(), pending.poolType());
        }
        return updated;
    }

    @Transactional
    public void updateRaceStatus(String raceId,
                                 CarryForwardRaceStatus raceStatus,
                                 java.time.Instant sourceUpdatedAt) {
        repository.findByRaceId(raceId)
                .filter(existing -> !isRaceFactStale(sourceUpdatedAt, existing))
                .ifPresent(existing -> repository.save(existing.withRaceStatus(raceStatus, sourceUpdatedAt)));
    }

    @Transactional
    public void updatePoolAvailability(CarryForwardPoolAvailabilityUpdateCommand command) {
        Objects.requireNonNull(command, "command");
        repository.findByRaceId(command.raceId())
                .ifPresentOrElse(
                        existing -> repository.save(applyPoolEvent(
                                existing,
                                command.poolType(),
                                command.availability(),
                                command.sourceUpdatedAt()
                        )),
                        () -> savePendingPoolEvent(command)
                );
    }

    private CarryForwardRaceScheduleProjection applyPoolEvent(CarryForwardRaceScheduleProjection existing,
                                                             String poolType,
                                                             CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability availability,
                                                             java.time.Instant sourceUpdatedAt) {
        if (isPoolFactStale(sourceUpdatedAt, existing)) {
            return existing;
        }
        return availability == CarryForwardPoolAvailabilityUpdateCommand.PoolAvailability.OFFERED
                ? existing.withPoolOffered(poolType, sourceUpdatedAt)
                : existing.withPoolUnavailable(poolType, sourceUpdatedAt);
    }

    private void savePendingPoolEvent(CarryForwardPoolAvailabilityUpdateCommand command) {
        pendingPoolEventRepository.findByRaceIdAndPoolType(command.raceId(), command.poolType())
                .filter(existing -> existing.sourceOccurredAt().isAfter(command.sourceUpdatedAt()))
                .ifPresentOrElse(
                        ignored -> {
                        },
                        () -> pendingPoolEventRepository.save(new PendingCarryForwardPoolEvent(
                                command.raceId(),
                                command.poolType(),
                                command.availability(),
                                command.sourceUpdatedAt()
                        ))
                );
    }

    private boolean isRaceFactStale(java.time.Instant sourceUpdatedAt, CarryForwardRaceScheduleProjection existing) {
        return sourceUpdatedAt.isBefore(existing.raceFactsUpdatedAt());
    }

    private boolean isPoolFactStale(java.time.Instant sourceUpdatedAt, CarryForwardRaceScheduleProjection existing) {
        return existing.poolFactsUpdatedAt() != null && sourceUpdatedAt.isBefore(existing.poolFactsUpdatedAt());
    }
}
