package com.zero.onlinesale.application.service;

import com.zero.onlinesale.application.port.in.command.PlaceOnlineBetCommand;
import com.zero.onlinesale.application.port.output.OnlineSaleEventPublisher;
import com.zero.onlinesale.application.port.output.OnlineSalePersistencePort;
import com.zero.onlinesale.domain.model.OnlineSaleReceipt;
import io.micrometer.observation.annotation.Observed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class OnlineSaleApplicationService {

    private static final System.Logger log = System.getLogger(OnlineSaleApplicationService.class.getName());

    private final OnlineSalePersistencePort persistencePort;
    private final OnlineSaleEventPublisher eventPublisher;

    public OnlineSaleApplicationService(OnlineSalePersistencePort persistencePort,
                                        OnlineSaleEventPublisher eventPublisher) {
        this.persistencePort = persistencePort;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    @Observed(name = "zero.online_sale.place_bet", contextualName = "online-sale.place-bet")
    public OnlineSaleReceipt placeOnlineBet(PlaceOnlineBetCommand command) {
        String requestId = resolveRequestId(command);
        PlaceOnlineBetCommand commandWithRequestId = new PlaceOnlineBetCommand(
                requestId,
                command.customerId(),
                command.meetingId(),
                command.raceNo(),
                command.betType(),
                command.amount(),
                command.currency(),
                command.selections()
        );
        OnlineSalePersistencePort.OnlineSaleRecord existing = persistencePort.findByRequestId(requestId).orElse(null);
        if (existing != null) {
            log.log(System.Logger.Level.INFO,
                    "online-sale idempotent replay requestId={0} saleId={1}",
                    requestId,
                    existing.saleId());
            return toReceipt(existing);
        }

        OnlineSalePersistencePort.OnlineSaleRecord saved = persistencePort.savePlacedBet(commandWithRequestId);
        OnlineSaleReceipt receipt = toReceipt(saved);
        log.log(System.Logger.Level.INFO,
                "online-sale placed requestId={0} saleId={1} meetingId={2} raceNo={3}",
                requestId,
                receipt.saleId(),
                receipt.meetingId(),
                receipt.raceNo());
        eventPublisher.publishSubmitted(receipt);
        return receipt;
    }

    @Transactional(readOnly = true)
    @Observed(name = "zero.online_sale.get_bet", contextualName = "online-sale.get-bet")
    public OnlineSaleReceipt getOnlineBet(UUID saleId) {
        OnlineSalePersistencePort.OnlineSaleRecord record = persistencePort.findBySaleId(saleId)
                .orElseThrow(() -> new IllegalArgumentException("online sale bet not found: " + saleId));
        return toReceipt(record);
    }

    @Transactional(readOnly = true)
    @Observed(name = "zero.online_sale.trace_bet", contextualName = "online-sale.trace-bet")
    public OnlineSaleReceipt getOnlineBetByCorrelationId(String correlationId) {
        OnlineSalePersistencePort.OnlineSaleRecord record = persistencePort.findByCorrelationId(correlationId)
                .orElseThrow(() -> new IllegalArgumentException("online sale bet not found for correlationId: " + correlationId));
        return toReceipt(record);
    }

    private OnlineSaleReceipt toReceipt(OnlineSalePersistencePort.OnlineSaleRecord record) {
        return new OnlineSaleReceipt(
                record.saleId(),
                record.requestId(),
                record.correlationId(),
                record.customerId(),
                record.meetingId(),
                record.raceNo(),
                record.betType(),
                record.amount(),
                record.currency(),
                record.selections(),
                record.status(),
                record.acceptedAt()
        );
    }

    private String resolveRequestId(PlaceOnlineBetCommand command) {
        if (command.requestId() != null && !command.requestId().isBlank()) {
            return command.requestId().trim();
        }
        return "sale-" + UUID.randomUUID();
    }
}
