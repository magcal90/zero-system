package com.zero.eventinfo.application.service;

import com.zero.eventinfo.application.port.in.command.BetSettledProjectionCommand;
import com.zero.eventinfo.application.port.in.command.BetRegisteredProjectionCommand;
import com.zero.eventinfo.application.port.in.command.DividendDeclaredProjectionCommand;
import com.zero.eventinfo.application.port.in.command.PoolTotalsProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceCancelledProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceCreatedProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceResultProjectionCommand;
import com.zero.eventinfo.application.port.in.command.RaceStatusProjectionCommand;
import com.zero.eventinfo.application.port.in.command.SettlementCompletedProjectionCommand;
import com.zero.eventinfo.application.port.in.command.WalletCreditProjectionCommand;
import com.zero.eventinfo.domain.model.PoolView;
import com.zero.eventinfo.domain.model.RaceView;
import com.zero.eventinfo.domain.model.RaceViewNotFoundException;
import com.zero.eventinfo.domain.model.SelectionRef;
import com.zero.eventinfo.domain.spi.RaceViewRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Application service that keeps the Event Info read model in sync with upstream domain events.
 */
public class RaceProjectionService {

    private final RaceViewRepository raceViewRepository;

    public RaceProjectionService(RaceViewRepository raceViewRepository) {
        this.raceViewRepository = Objects.requireNonNull(raceViewRepository, "raceViewRepository must not be null");
    }

    public RaceView onRaceCreated(RaceCreatedProjectionCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        RaceView raceView = raceViewRepository.findById(command.raceId())
                .map(existing -> applyMetadata(existing,
                        command.meetingName(), command.venue(), command.scheduledStartTime()))
                .orElseGet(() -> RaceView.schedule(
                        command.raceId(),
                        command.meetingId(),
                        command.raceNumber(),
                        command.scheduledStartTime(),
                        command.meetingName(),
                        command.venue(),
                        command.occurredAt()));
        return raceViewRepository.save(raceView);
    }

    public RaceView onRaceOpened(RaceStatusProjectionCommand command) {
        RaceView raceView = upsertRace(command);
        raceView.applyRaceOpened(command.occurredAt());
        return raceViewRepository.save(raceView);
    }

    public RaceView onRaceClosed(RaceStatusProjectionCommand command) {
        RaceView raceView = upsertRace(command);
        raceView.applyRaceClosed(command.occurredAt());
        return raceViewRepository.save(raceView);
    }

    public RaceView onRaceClosed(UUID raceId, Instant occurredAt) {
        RaceView raceView = load(raceId);
        raceView.applyRaceClosed(occurredAt);
        return raceViewRepository.save(raceView);
    }

    public RaceView onRaceResult(RaceResultProjectionCommand command) {
        RaceView raceView = load(command.raceId());
        raceView.applyRaceResult(command.officialOutcome(), command.publishedAt());
        return raceViewRepository.save(raceView);
    }

    public RaceView onRaceCancelled(RaceCancelledProjectionCommand command) {
        RaceView raceView = load(command.raceId());
        raceView.applyRaceCancelled(command.reason(), command.occurredAt());
        return raceViewRepository.save(raceView);
    }

    public RaceView onPoolTotalsUpdated(PoolTotalsProjectionCommand command) {
        RaceView raceView = load(command.raceId());
        raceView.upsertPool(command.poolId(), command.poolCode());
        raceView.updatePoolTotals(command.poolId(), command.poolCode(), command.totalStakeCents(), command.updatedAt());
        return raceViewRepository.save(raceView);
    }

    public RaceView onBetRegistered(BetRegisteredProjectionCommand command) {
        return raceViewRepository.findByPoolId(command.poolId())
                .map(raceView -> {
                    PoolView poolView = raceView.pool(command.poolId());
                    if (poolView == null) {
                        return raceView;
                    }
                    SelectionRef selectionRef = command.hasSelectionMasks()
                            ? SelectionRef.fromMasks(
                            command.selectionMask1(),
                            command.selectionMask2(),
                            command.selectionMask3(),
                            command.selectionMask4())
                            : null;
                    if (command.selectionKey() == null && selectionRef == null) {
                        raceView.updatePoolTotals(command.poolId(), poolView.poolCode(), command.poolTotalCents(), command.occurredAt());
                    } else {
                        raceView.updatePoolSelectionTotal(
                                command.poolId(),
                                poolView.poolCode(),
                                command.poolTotalCents(),
                                command.selectionKey(),
                                selectionRef,
                                command.selectionTotalCents(),
                                command.occurredAt()
                        );
                    }
                    return raceViewRepository.save(raceView);
                })
                .orElse(null);
    }

    public RaceView onDividendDeclared(DividendDeclaredProjectionCommand command) {
        return raceViewRepository.findById(command.raceId())
                .map(raceView -> {
                    raceView.declareDividend(command.poolId(), command.declaredDividendCents(), command.declaredAt());
                    return raceViewRepository.save(raceView);
                })
                .orElse(null);
    }

    public RaceView onSettlementCompleted(SettlementCompletedProjectionCommand command) {
        return raceViewRepository.findByPoolId(command.poolId())
                .map(raceView -> {
                    raceView.applyPoolSettlement(command.poolId(), command.totalPayoutCents(), command.completedAt());
                    return raceViewRepository.save(raceView);
                })
                .orElse(null);
    }

    public RaceView onBetSettled(BetSettledProjectionCommand command) {
        RaceView raceView = load(command.raceId());
        raceView.recordBetSettlement(command.payoutCents(), command.occurredAt());
        return raceViewRepository.save(raceView);
    }

    public RaceView onWalletCredit(WalletCreditProjectionCommand command) {
        RaceView raceView = load(command.raceId());
        raceView.recordWalletCredit(command.creditCents(), command.occurredAt());
        return raceViewRepository.save(raceView);
    }

    private RaceView upsertRace(RaceStatusProjectionCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        return raceViewRepository.findById(command.raceId())
                .map(existing -> updateExisting(existing, command))
                .orElseGet(() -> RaceView.schedule(
                        command.raceId(),
                        command.meetingId(),
                        command.raceNumber(),
                        command.scheduledStartTime(),
                        command.meetingName(),
                        command.venue(),
                        command.occurredAt()));
    }

    private RaceView updateExisting(RaceView existing, RaceStatusProjectionCommand command) {
        existing.updateSchedule(command.scheduledStartTime());
        existing.updateMetadata(command.meetingName(), command.venue());
        return existing;
    }

    private RaceView applyMetadata(RaceView existing, String meetingName, String venue, java.time.OffsetDateTime scheduledStartTime) {
        existing.updateSchedule(scheduledStartTime);
        existing.updateMetadata(meetingName, venue);
        return existing;
    }

    private RaceView load(UUID raceId) {
        return raceViewRepository.findById(raceId)
                .orElseThrow(() -> new RaceViewNotFoundException(raceId));
    }
}
