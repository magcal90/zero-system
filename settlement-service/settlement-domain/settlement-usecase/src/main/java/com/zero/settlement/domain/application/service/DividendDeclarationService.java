package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.dividend.CarryForwardDividendDeclaredData;
import com.zero.common.domain.events.dividend.DividendDeclaredData;
import com.zero.settlement.domain.application.service.model.DeclareDividendCommand;
import com.zero.settlement.domain.application.service.model.DividendRecord;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Application service responsible for declaring dividends and emitting the corresponding events.
 */
public class DividendDeclarationService {

    private static final String EVENT_TYPE_DIVIDEND_DECLARED = "betting.dividend.declared.v1";
    private static final String EVENT_TYPE_CARRY_FORWARD_DIVIDEND_DECLARED = "settlement.carry-forward.dividend-declared.v1";
    private static final String EVENT_VERSION = "v1";
    private static final String EVENT_SOURCE = "settlement-service";

    private final DividendRepository dividendRepository;
    private final SettlementEventGateway eventGateway;
    private final Clock clock;

    public DividendDeclarationService(DividendRepository dividendRepository,
                                      SettlementEventGateway eventGateway,
                                      Clock clock) {
        this.dividendRepository = Objects.requireNonNull(dividendRepository, "dividendRepository");
        this.eventGateway = Objects.requireNonNull(eventGateway, "eventGateway");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public DividendDeclarationService(DividendRepository dividendRepository,
                                      SettlementEventGateway eventGateway) {
        this(dividendRepository, eventGateway, Clock.systemUTC());
    }

    @Transactional
    public DividendRecord declare(DeclareDividendCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Instant declaredAt = command.declaredAt() != null ? command.declaredAt() : clock.instant();
        String dividendId = UUID.randomUUID().toString();

        DividendRecord record = new DividendRecord(
                dividendId,
                command.poolId(),
                command.raceId(),
                declaredAt,
                command.dividends(),
                command.ruleVersion(),
                command.roundingMode(),
                command.currency(),
                command.carryForwardAmount(),
                command.carryForward(),
                command.resultRows(),
                command.poolOutcome(),
                command.poolType()
        );
        dividendRepository.save(record);

        DividendDeclaredData payload = new DividendDeclaredData(
                command.poolId(),
                command.raceId(),
                declaredAt,
                command.dividends(),
                command.ruleVersion(),
                command.roundingMode(),
                command.currency(),
                command.carryForwardAmount(),
                command.carryForward(),
                1,
                1,
                0
        );

        EventEnvelope<DividendDeclaredData> envelope = new EventEnvelope<>(
                UUID.randomUUID().toString(),
                EVENT_TYPE_DIVIDEND_DECLARED,
                EVENT_VERSION,
                declaredAt,
                command.poolId(),
                EVENT_SOURCE,
                payload
        );
        eventGateway.publishDividendDeclared(envelope);
        if (shouldPublishCarryForwardDeclared(command)) {
            CarryForwardDividendDeclaredData carryForwardPayload = new CarryForwardDividendDeclaredData(
                    dividendId,
                    command.raceId(),
                    command.poolType(),
                    command.carryForwardAmount(),
                    declaredAt
            );
            EventEnvelope<CarryForwardDividendDeclaredData> carryForwardEnvelope = new EventEnvelope<>(
                    UUID.randomUUID().toString(),
                    EVENT_TYPE_CARRY_FORWARD_DIVIDEND_DECLARED,
                    EVENT_VERSION,
                    declaredAt,
                    dividendId,
                    EVENT_SOURCE,
                    carryForwardPayload
            );
            eventGateway.publishCarryForwardDividendDeclared(carryForwardEnvelope);
        }
        return record;
    }

    private boolean shouldPublishCarryForwardDeclared(DeclareDividendCommand command) {
        return "CARRY_FORWARD".equals(command.poolOutcome())
                && command.carryForwardAmount() != null
                && command.carryForwardAmount().signum() > 0
                && isActiveJackpotProduct(command.poolType());
    }

    private boolean isActiveJackpotProduct(String poolType) {
        if (poolType == null || poolType.isBlank()) {
            return false;
        }
        return switch (poolType.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "TIERCE", "TCE", "TRIO", "TRO", "TRI", "QUARTET", "QTT" -> true;
            default -> false;
        };
    }
}
