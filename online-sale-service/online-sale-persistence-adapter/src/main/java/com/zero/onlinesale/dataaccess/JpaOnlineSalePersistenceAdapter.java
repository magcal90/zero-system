package com.zero.onlinesale.dataaccess;

import com.zero.onlinesale.application.port.in.command.PlaceOnlineBetCommand;
import com.zero.onlinesale.application.port.output.OnlineSalePersistencePort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class JpaOnlineSalePersistenceAdapter implements OnlineSalePersistencePort {

    private final OnlineSaleBetJpaRepository repository;

    public JpaOnlineSalePersistenceAdapter(OnlineSaleBetJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public OnlineSaleRecord savePlacedBet(PlaceOnlineBetCommand command) {
        UUID saleId = UUID.randomUUID();
        Instant acceptedAt = Instant.now();

        OnlineSaleBetEntity entity = new OnlineSaleBetEntity();
        entity.setSaleId(saleId);
        entity.setRequestId(command.requestId());
        entity.setCorrelationId(command.requestId());
        entity.setCustomerId(command.customerId());
        entity.setMeetingId(command.meetingId());
        entity.setRaceNo(command.raceNo());
        entity.setBetType(command.betType());
        entity.setAmount(command.amount());
        entity.setCurrency(command.currency());
        entity.setSelections(command.selections().stream().map(String::valueOf).collect(Collectors.joining(",")));
        entity.setAcceptedAt(acceptedAt);
        repository.save(entity);

        return new OnlineSaleRecord(
                saleId,
                command.requestId(),
                command.requestId(),
                command.customerId(),
                command.meetingId(),
                command.raceNo(),
                command.betType(),
                command.amount(),
                command.currency(),
                command.selections(),
                "PLACED",
                acceptedAt
        );
    }

    @Override
    public Optional<OnlineSaleRecord> findBySaleId(UUID saleId) {
        return repository.findById(saleId).map(this::toRecord);
    }

    @Override
    public Optional<OnlineSaleRecord> findByRequestId(String requestId) {
        return repository.findByRequestId(requestId).map(this::toRecord);
    }

    @Override
    public Optional<OnlineSaleRecord> findByCorrelationId(String correlationId) {
        return repository.findByCorrelationId(correlationId).map(this::toRecord);
    }

    private OnlineSaleRecord toRecord(OnlineSaleBetEntity entity) {
        return new OnlineSaleRecord(
                entity.getSaleId(),
                entity.getRequestId(),
                entity.getCorrelationId(),
                entity.getCustomerId(),
                entity.getMeetingId(),
                entity.getRaceNo(),
                entity.getBetType(),
                entity.getAmount(),
                entity.getCurrency(),
                parseSelections(entity.getSelections()),
                "PLACED",
                entity.getAcceptedAt()
        );
    }

    private List<Integer> parseSelections(String selections) {
        if (selections == null || selections.isBlank()) {
            return List.of();
        }
        return java.util.Arrays.stream(selections.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Integer::valueOf)
                .toList();
    }
}
