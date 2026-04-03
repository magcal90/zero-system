package com.zero.common.application.messaging;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.EventEnvelope;
import com.zero.common.domain.events.wallet.WalletDebitedData;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JsonEventEnvelopeReaderTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
    private final JsonEventEnvelopeReader reader = new JsonEventEnvelopeReader(objectMapper);

    @Test
    void readsPlainEnvelope() throws Exception {
        String payload = """
                {
                  "eventId":"evt-1",
                  "eventType":"account.wallet.debited.v1",
                  "eventVersion":"v1",
                  "occurredAt":"2026-03-13T10:15:30Z",
                  "producedAt":"2026-03-13T10:15:31Z",
                  "correlationId":"corr-1",
                  "source":"wallet-service",
                  "payload":{
                    "accountId":"acct-1",
                    "walletId":"wallet-1",
                    "transactionId":"txn-1",
                    "amount":10.0,
                    "balanceAfter":90.0,
                    "currency":"HKD",
                    "referenceId":"ticket-1",
                    "debitedAt":"2026-03-13T10:15:30Z"
                  }
                }
                """;

        EventEnvelope<WalletDebitedData> envelope = reader.fromJson(payload.getBytes(), WalletDebitedData.class);

        assertThat(envelope.eventType()).isEqualTo("account.wallet.debited.v1");
        assertThat(envelope.correlationId()).isEqualTo("corr-1");
        assertThat(envelope.payload().referenceId()).isEqualTo("ticket-1");
    }

    @Test
    void unwrapsDebeziumConnectEnvelope() throws Exception {
        EventEnvelope<WalletDebitedData> envelope = EventEnvelope.<WalletDebitedData>builder(
                        "evt-2",
                        "account.wallet.debited.v1",
                        "v1",
                        Instant.parse("2026-03-13T10:15:30Z"),
                        "wallet-service",
                        new WalletDebitedData(
                                "wallet-1",
                                "acct-1",
                                "txn-1",
                                BigDecimal.TEN,
                                new BigDecimal("90.00"),
                                "HKD",
                                "ticket-1",
                                Instant.parse("2026-03-13T10:15:30Z")))
                .correlationId("corr-2")
                .producedAt(Instant.parse("2026-03-13T10:15:31Z"))
                .partitionKey("ticket-1")
                .metadata(Map.of("traceId", "trace-1"))
                .build();

        Map<String, Object> envelopePayload = objectMapper.convertValue(envelope, new TypeReference<>() {
        });
        envelopePayload.put("eventId", envelope.eventId());
        String payload = objectMapper.writeValueAsString(Map.of(
                "schema", Map.of("type", "struct"),
                "payload", envelopePayload
        ));

        assertThat(payload).contains("\"eventId\":\"evt-2\"");

        EventEnvelope<WalletDebitedData> parsed = reader.fromJson(payload.getBytes(), WalletDebitedData.class);

        assertThat(parsed.eventId()).isEqualTo("evt-2");
        assertThat(parsed.payload().amount()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(parsed.metadata()).containsEntry("traceId", "trace-1");
    }
}
