package com.zero.wagering.messaging;

import tools.jackson.core.type.TypeReference;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.application.messaging.JsonEventEnvelopeReader;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.SelectionFormat;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.bets.OnlineSaleBetPlacementRequestedData;
import com.zero.wagering.domain.application.service.BetEntryCommand;
import com.zero.wagering.domain.application.service.BetSelectionCommand;
import com.zero.wagering.domain.application.service.PlaceBetApplicationService;
import com.zero.wagering.domain.application.service.PlaceBetCommand;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
class OnlineSaleBetPlacementRequestedConsumer {

    private static final Logger log = LoggerFactory.getLogger(OnlineSaleBetPlacementRequestedConsumer.class);
    private static final String EVENT_TYPE = "online-sale.bet-placement-requested.v1";
    private static final String CHANNEL = "ONLINE_SALE";
    private static final TypeReference<EventEnvelope<OnlineSaleBetPlacementRequestedData>> TYPE = new TypeReference<>() { };

    private final JsonEventEnvelopeReader jsonEnvelopeReader;
    private final PlaceBetApplicationService placeBetApplicationService;

    OnlineSaleBetPlacementRequestedConsumer(JsonEventEnvelopeReader jsonEnvelopeReader,
                                            PlaceBetApplicationService placeBetApplicationService) {
        this.jsonEnvelopeReader = jsonEnvelopeReader;
        this.placeBetApplicationService = placeBetApplicationService;
    }

    @KafkaListener(topics = KafkaTopics.WAGERING_COMMANDS, groupId = "wagering-online-sale-place-bet")
    public void onMessage(@Payload byte[] message, ConsumerRecord<String, byte[]> record) {
        try {
            EventEnvelope<OnlineSaleBetPlacementRequestedData> envelope = jsonEnvelopeReader.fromJson(message, TYPE);
            if (!EVENT_TYPE.equals(envelope.eventType())) {
                return;
            }
            placeBetApplicationService.placeBet(toDomainCommand(envelope.payload()));
        } catch (RuntimeException ex) {
            log.error("Failed to process online-sale command on topic {} partition {} offset {}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to process online-sale command on topic {} partition {} offset {}",
                    record.topic(), record.partition(), record.offset(), ex);
            throw new IllegalStateException("Unable to process online sale place bet command", ex);
        }
    }

    private PlaceBetCommand toDomainCommand(OnlineSaleBetPlacementRequestedData payload) {
        String saleId = requiredText(payload.saleId(), "saleId");
        String requestId = payload.requestId() == null || payload.requestId().isBlank()
                ? saleId
                : payload.requestId().trim();
        BetPoolType poolType = toPoolType(payload.betType());
        List<Long> masks = payload.selections().stream().map(Integer::longValue).toList();

        BetSelectionCommand selection = new BetSelectionCommand(
                poolType,
                SelectionFormat.SIMPLE,
                masks,
                Math.max(1, masks.size()),
                Map.of(
                        "meetingId", payload.meetingId(),
                        "raceNo", String.valueOf(payload.raceNo()),
                        "source", "online-sale"
                )
        );

        BetEntryCommand bet = new BetEntryCommand(
                saleId,
                poolType.name(),
                BigDecimal.ONE,
                payload.amount(),
                1,
                payload.amount(),
                selection
        );

        return new PlaceBetCommand(
                "online-" + saleId,
                requestId,
                requestId,
                requiredText(payload.customerId(), "customerId"),
                CHANNEL,
                requiredText(payload.currency(), "currency"),
                List.of(bet)
        );
    }

    private BetPoolType toPoolType(String betType) {
        String normalized = requiredText(betType, "betType").toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "WIN" -> BetPoolType.WIN;
            case "PLACE", "PLA" -> BetPoolType.PLACE;
            case "FORECAST", "FCT" -> BetPoolType.FORECAST;
            case "PLACE_FORECAST", "PFT" -> BetPoolType.PLACE_FORECAST;
            case "TIERCE", "TCE" -> BetPoolType.TIERCE;
            case "TRIO", "TRO" -> BetPoolType.TRIO;
            case "QUARTET", "QTT" -> BetPoolType.QUARTET;
            case "QUADRO", "QAD" -> BetPoolType.QUADRO;
            case "TRIPLE_TRIO", "TTT" -> BetPoolType.TRIPLE_TRIO;
            case "ROLL_WIN", "RW" -> BetPoolType.ROLL_WIN;
            default -> throw new IllegalArgumentException("Unsupported online-sale betType: " + betType);
        };
    }

    private String requiredText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
