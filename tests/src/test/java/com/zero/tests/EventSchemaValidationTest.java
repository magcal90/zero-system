package com.zero.tests;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zero.common.infra.schema.EnvelopeValidator;
import com.zero.common.infra.schema.PayloadValidator;
import com.zero.common.infra.schema.SchemaRegistryResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.UUID;

import com.zero.common.infra.schema.ContractViolationException;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EventSchemaValidationTest {

    private SchemaRegistryResolver resolver;
    private EnvelopeValidator envelopeValidator;
    private PayloadValidator payloadValidator;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        String basePath = Paths.get("..", "docs", "schemas").toAbsolutePath().normalize().toString();
        resolver = new SchemaRegistryResolver(basePath, objectMapper);
        envelopeValidator = new EnvelopeValidator(resolver);
        payloadValidator = new PayloadValidator(resolver);
    }

    @Test
    void betPlacedPayloadValidates() {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("betId", UUID.randomUUID().toString());
        payload.put("accountId", UUID.randomUUID().toString());
        payload.put("poolId", UUID.randomUUID().toString());
        payload.put("unitPrice", 10.0);
        payload.put("numCombinations", 1);
        payload.put("totalStake", 10.0);
        payload.put("currency", "SGD");

        ObjectNode envelope = createEnvelope("betting.bet.placed.v1", "https://schemas.zero-project.io/events/betting.bet.placed.v1.json", payload, UUID.randomUUID().toString());
        envelopeValidator.validate(envelope);
        payloadValidator.validate("https://schemas.zero-project.io/events/betting.bet.placed.v1.json", payload);
    }

    @Test
    void walletDebitedPayloadFailsWhenCurrencyMissing() {
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("walletId", UUID.randomUUID().toString());
        payload.put("transactionId", UUID.randomUUID().toString());
        payload.put("accountId", UUID.randomUUID().toString());
        payload.put("amount", 25.0);

        ObjectNode envelope = createEnvelope("account.wallet.debited.v1", "https://schemas.zero-project.io/events/account.wallet.debited.v1.json", payload, UUID.randomUUID().toString());
        envelopeValidator.validate(envelope);
        assertThrows(ContractViolationException.class, () -> payloadValidator.validate("https://schemas.zero-project.io/events/account.wallet.debited.v1.json", payload));
    }

    private ObjectNode createEnvelope(String topic, String schemaRef, ObjectNode payload, String partitionKey) {
        ObjectNode envelope = objectMapper.createObjectNode();
        envelope.put("id", UUID.randomUUID().toString());
        envelope.put("type", topic);
        envelope.put("version", Integer.parseInt(topic.substring(topic.lastIndexOf(".v") + 2)));
        envelope.put("occurredAt", "2025-09-26T00:00:00Z");
        envelope.put("producedAt", "2025-09-26T00:00:01Z");
        envelope.put("source", "test-suite");
        envelope.put("partitionKey", partitionKey);
        envelope.put("schemaRef", schemaRef);
        envelope.set("payload", payload);
        return envelope;
    }
}
