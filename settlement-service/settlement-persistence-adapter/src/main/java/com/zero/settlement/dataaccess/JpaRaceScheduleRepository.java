package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceCandidate;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleProjection;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceScheduleProjectionRepository;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardRaceStatus;
import com.zero.settlement.domain.application.service.carryforward.RaceScheduleRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
class JpaRaceScheduleRepository implements RaceScheduleRepository, CarryForwardRaceScheduleProjectionRepository {

    private static final Comparator<CarryForwardRaceCandidate> TARGET_ORDER =
            Comparator.comparing(CarryForwardRaceCandidate::scheduledStartTime)
                    .thenComparingInt(CarryForwardRaceCandidate::raceNumber)
                    .thenComparing(CarryForwardRaceCandidate::raceId);

    private final CarryForwardRaceScheduleJpaRepository repository;

    JpaRaceScheduleRepository(CarryForwardRaceScheduleJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<CarryForwardRaceCandidate> findCandidateRacesInMeeting(String sourceMeetingId,
                                                                       Instant afterScheduledStartTime,
                                                                       int afterRaceSequence,
                                                                       String poolType) {
        return repository.findByMeetingIdAndScheduledStartTimeGreaterThanEqual(sourceMeetingId, afterScheduledStartTime)
                .stream()
                .filter(entity -> isAfterSource(entity, afterScheduledStartTime, afterRaceSequence))
                .map(this::toCandidate)
                .filter(candidate -> isEligibleRaceStatus(candidate.raceStatus()))
                .filter(candidate -> offersPoolType(candidate, poolType))
                .sorted(TARGET_ORDER)
                .toList();
    }

    @Override
    public List<CarryForwardRaceCandidate> findCandidateRacesInZone(String zone,
                                                                    Instant afterScheduledStartTime,
                                                                    String sourceRaceId,
                                                                    String poolType) {
        return repository.findByZoneCodeIgnoreCaseAndScheduledStartTimeGreaterThanEqual(zone, afterScheduledStartTime)
                .stream()
                .filter(entity -> !sourceRaceId.equals(entity.getRaceId()))
                .map(this::toCandidate)
                .filter(candidate -> isEligibleRaceStatus(candidate.raceStatus()))
                .filter(candidate -> offersPoolType(candidate, poolType))
                .sorted(TARGET_ORDER)
                .toList();
    }

    @Override
    public Optional<CarryForwardRaceScheduleProjection> findByRaceId(String raceId) {
        return repository.findById(raceId).map(this::toProjection);
    }

    @Override
    public void save(CarryForwardRaceScheduleProjection projection) {
        repository.save(toEntity(projection));
    }

    private CarryForwardRaceCandidate toCandidate(CarryForwardRaceScheduleEntity entity) {
        return new CarryForwardRaceCandidate(
                entity.getRaceId(),
                entity.getMeetingId(),
                entity.getMeetingCode(),
                entity.getZoneCode(),
                entity.getRaceNumber(),
                entity.getScheduledStartTime(),
                raceStatus(entity.getRaceStatus()),
                offeredPoolTypes(entity)
        );
    }

    private CarryForwardRaceScheduleProjection toProjection(CarryForwardRaceScheduleEntity entity) {
        return new CarryForwardRaceScheduleProjection(
                entity.getRaceId(),
                entity.getMeetingId(),
                entity.getMeetingCode(),
                entity.getZoneCode(),
                entity.getRaceNumber(),
                entity.getScheduledStartTime(),
                raceStatus(entity.getRaceStatus()),
                offeredPoolTypes(entity.getOfferedPoolCodes()),
                offeredPoolTypes(entity.getUnavailablePoolCodes()),
                entity.getRaceFactsUpdatedAt(),
                entity.getPoolFactsUpdatedAt(),
                entity.getUpdatedAt()
        );
    }

    private CarryForwardRaceScheduleEntity toEntity(CarryForwardRaceScheduleProjection projection) {
        return new CarryForwardRaceScheduleEntity(
                projection.raceId(),
                projection.meetingId(),
                projection.meetingCode(),
                projection.zone(),
                projection.raceNumber(),
                projection.scheduledStartTime(),
                projection.raceStatus().name(),
                sorted(projection.offeredPoolTypes()),
                sorted(projection.unavailablePoolTypes()),
                projection.raceFactsUpdatedAt(),
                projection.poolFactsUpdatedAt(),
                projection.updatedAt()
        );
    }

    private boolean offersPoolType(CarryForwardRaceCandidate candidate, String poolType) {
        return candidate.availablePoolTypes().contains(canonicalPoolType(poolType));
    }

    private boolean isAfterSource(CarryForwardRaceScheduleEntity entity,
                                  Instant afterScheduledStartTime,
                                  int afterRaceSequence) {
        return entity.getScheduledStartTime().isAfter(afterScheduledStartTime)
                || (entity.getScheduledStartTime().equals(afterScheduledStartTime)
                && entity.getRaceNumber() > afterRaceSequence);
    }

    private boolean isEligibleRaceStatus(CarryForwardRaceStatus status) {
        return status == CarryForwardRaceStatus.SCHEDULED
                || status == CarryForwardRaceStatus.OPEN
                || status == CarryForwardRaceStatus.AVAILABLE;
    }

    private Set<String> offeredPoolTypes(CarryForwardRaceScheduleEntity entity) {
        Set<String> unavailable = offeredPoolTypes(entity.getUnavailablePoolCodes());
        return offeredPoolTypes(entity.getOfferedPoolCodes()).stream()
                .filter(poolType -> !unavailable.contains(poolType))
                .collect(Collectors.toUnmodifiableSet());
    }

    private Set<String> offeredPoolTypes(List<String> poolCodes) {
        return poolCodes.stream()
                .map(this::canonicalPoolType)
                .filter(Objects::nonNull)
                .collect(Collectors.toUnmodifiableSet());
    }

    private CarryForwardRaceStatus raceStatus(String status) {
        if (status == null || status.isBlank()) {
            return CarryForwardRaceStatus.UNAVAILABLE;
        }
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "SCHEDULED" -> CarryForwardRaceStatus.SCHEDULED;
            case "OPEN", "OPENED" -> CarryForwardRaceStatus.OPEN;
            case "AVAILABLE" -> CarryForwardRaceStatus.AVAILABLE;
            case "CANCELLED", "CANCELED" -> CarryForwardRaceStatus.CANCELLED;
            case "ABANDONED" -> CarryForwardRaceStatus.ABANDONED;
            case "VOID" -> CarryForwardRaceStatus.VOID;
            case "COMPLETED", "CLOSED", "RESULTED", "SETTLED" -> CarryForwardRaceStatus.COMPLETED;
            default -> CarryForwardRaceStatus.UNAVAILABLE;
        };
    }

    private String canonicalPoolType(String poolCode) {
        if (poolCode == null || poolCode.isBlank()) {
            return null;
        }
        return switch (poolCode.trim().toUpperCase(Locale.ROOT)) {
            case "TIERCE", "TCE" -> "TIERCE";
            case "TRIO", "TRO", "TRI" -> "TRIO";
            case "QUARTET", "QTT" -> "QUARTET";
            case "QUADRO", "QDO" -> "QUADRO";
            case "DOUBLE_TRIO", "DTR" -> "DOUBLE_TRIO";
            case "TRIPLE_TRIO", "TTR" -> "TRIPLE_TRIO";
            default -> null;
        };
    }

    private List<String> sorted(Set<String> values) {
        List<String> sortedValues = new ArrayList<>(values);
        Collections.sort(sortedValues);
        return sortedValues;
    }
}
