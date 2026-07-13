package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.pool.PoolSnapshotData;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardInstruction;
import com.zero.settlement.domain.application.service.carryforward.CarryForwardInstructionRepository;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public class DividendQueryService {

    private final DividendRepository dividendRepository;
    private final ResultingInputRepository resultingInputRepository;
    private final CarryForwardInstructionRepository carryForwardInstructionRepository;

    public DividendQueryService(DividendRepository dividendRepository,
                                ResultingInputRepository resultingInputRepository) {
        this(dividendRepository, resultingInputRepository, null);
    }

    public DividendQueryService(DividendRepository dividendRepository,
                                ResultingInputRepository resultingInputRepository,
                                CarryForwardInstructionRepository carryForwardInstructionRepository) {
        this.dividendRepository = dividendRepository;
        this.resultingInputRepository = resultingInputRepository;
        this.carryForwardInstructionRepository = carryForwardInstructionRepository;
    }

    public RaceDividendSnapshot getRaceDividendSnapshot(String raceId) {
        Map<String, String> poolTypes = resultingInputRepository.findSnapshotsByRaceId(raceId).stream()
                .collect(Collectors.toMap(
                        PoolSnapshotData::poolId,
                        PoolSnapshotData::poolType,
                        (left, right) -> left
                ));
        List<DividendRecord> records = dividendRepository.findByRaceId(raceId);
        Map<String, CarryForwardInstructionView> instructions = instructionsBySourceDeclaration(records);
        List<DeclaredDividendView> declarations = records.stream()
                .map(record -> toView(record, poolTypes.get(record.poolId()),
                        instructions.get(record.dividendId())))
                .toList();
        Map<String, String> dividendsByType = new LinkedHashMap<>();
        for (DeclaredDividendView declaration : declarations) {
            String normalizedPoolType = normalizePoolType(declaration.poolType());
            if (normalizedPoolType == null || dividendsByType.containsKey(normalizedPoolType)) {
                continue;
            }
            String minimum = minDividend(declaration.dividends());
            if (minimum != null) {
                dividendsByType.put(normalizedPoolType, minimum);
            }
        }
        return new RaceDividendSnapshot(raceId, dividendsByType, declarations);
    }

    public Optional<CarryForwardInstructionView> findCarryForwardInstruction(String sourceDividendDeclarationId) {
        if (carryForwardInstructionRepository == null) {
            return Optional.empty();
        }
        return carryForwardInstructionRepository.findBySourceDividendDeclarationId(sourceDividendDeclarationId).stream()
                .findFirst()
                .map(this::toView);
    }

    private Map<String, CarryForwardInstructionView> instructionsBySourceDeclaration(List<DividendRecord> records) {
        if (carryForwardInstructionRepository == null || records == null || records.isEmpty()) {
            return Map.of();
        }
        List<String> declarationIds = records.stream()
                .map(DividendRecord::dividendId)
                .toList();
        return carryForwardInstructionRepository.findBySourceDividendDeclarationIds(declarationIds).stream()
                .map(this::toView)
                .collect(Collectors.toMap(
                        CarryForwardInstructionView::sourceDividendDeclarationId,
                        Function.identity(),
                        (left, right) -> left
                ));
    }

    private DeclaredDividendView toView(DividendRecord record,
                                        String poolType,
                                        CarryForwardInstructionView carryForwardInstruction) {
        String effectivePoolType = record.poolType() == null ? poolType : record.poolType();
        return new DeclaredDividendView(
                record.poolId(),
                record.raceId(),
                effectivePoolType,
                record.declaredAt(),
                record.dividends(),
                record.ruleVersion(),
                record.roundingMode(),
                record.currency(),
                record.carryForwardAmount(),
                record.resultRows(),
                record.poolOutcome(),
                carryForwardInstruction
        );
    }

    private CarryForwardInstructionView toView(CarryForwardInstruction instruction) {
        return new CarryForwardInstructionView(
                instruction.instructionId(),
                instruction.sourceDividendDeclarationId(),
                instruction.sourceRaceId(),
                instruction.sourceMeetingId(),
                instruction.sourceMeetingCode(),
                instruction.sourceZone().orElse(null),
                instruction.sourceScheduledStartTime(),
                instruction.sourceRaceNumber(),
                instruction.poolType(),
                instruction.carryForwardAmount(),
                instruction.targetRaceId().orElse(null),
                instruction.targetMeetingId().orElse(null),
                instruction.targetZone().orElse(null),
                instruction.targetPoolType(),
                instruction.resolutionStatus().name(),
                instruction.resolutionReason().orElse(null),
                instruction.retryable(),
                instruction.resolvedAt().orElse(null),
                instruction.createdAt(),
                instruction.updatedAt()
        );
    }

    private String minDividend(Map<Integer, BigDecimal> dividends) {
        if (dividends == null || dividends.isEmpty()) {
            return null;
        }
        return dividends.values().stream()
                .filter(java.util.Objects::nonNull)
                .min(BigDecimal::compareTo)
                .map(BigDecimal::toPlainString)
                .orElse(null);
    }

    private String normalizePoolType(String input) {
        if (input == null) {
            return null;
        }
        String upper = input.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case "WIN" -> "WIN";
            case "PLA", "PLACE" -> "PLA";
            case "FCT", "FORECAST" -> "FCT";
            case "PFT", "PLACE_FORECAST" -> "PFT";
            default -> null;
        };
    }

    public record RaceDividendSnapshot(
            String raceId,
            Map<String, String> dividendsByType,
            List<DeclaredDividendView> declarations
    ) {
    }

    public record DeclaredDividendView(
            String poolId,
            String raceId,
            String poolType,
            Instant declaredAt,
            Map<Integer, BigDecimal> dividends,
            String ruleVersion,
            String roundingMode,
            String currency,
            BigDecimal carryForwardAmount,
            List<DividendDeclarationLine> resultRows,
            String poolOutcome,
            CarryForwardInstructionView carryForwardInstruction
    ) {
    }

    public record CarryForwardInstructionView(
            String instructionId,
            String sourceDividendDeclarationId,
            String sourceRaceId,
            String sourceMeetingId,
            String sourceMeetingCode,
            String sourceZone,
            Instant sourceScheduledStartTime,
            int sourceRaceNumber,
            String poolType,
            BigDecimal carryForwardAmount,
            String targetRaceId,
            String targetMeetingId,
            String targetZone,
            String targetPoolType,
            String resolutionStatus,
            String resolutionReason,
            boolean retryable,
            Instant resolvedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
