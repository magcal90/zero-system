package com.zero.settlement.domain.application.service;

import com.zero.common.domain.events.EventEnvelope;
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
                command.poolOutcome()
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
        return record;
    }
}
