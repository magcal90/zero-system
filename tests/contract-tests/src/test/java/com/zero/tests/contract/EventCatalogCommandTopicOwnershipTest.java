package com.zero.tests.contract;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class EventCatalogCommandTopicOwnershipTest {

    private static final Set<String> WALLET_COMMAND_EVENTS = Set.of(
            "wallet-debit-requested",
            "wallet-credit-requested",
            "wallet-refund-requested"
    );

    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    @Test
    void walletCommandsUseWalletCommandTopic() throws IOException {
        Path catalogPath = Path.of("..", "..", "docs", "contracts", "events", "event-catalog.yaml")
                .toAbsolutePath()
                .normalize();

        Map<String, Object> catalog = yamlMapper.readValue(catalogPath.toFile(), new TypeReference<>() {
        });
        Object contractsRaw = catalog.get("contracts");
        assertNotNull(contractsRaw, "event catalog must include contracts");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> contracts = (List<Map<String, Object>>) contractsRaw;

        Map<String, String> topicsByEvent = contracts.stream()
                .filter(contract -> WALLET_COMMAND_EVENTS.contains((String) contract.get("eventName")))
                .collect(Collectors.toMap(
                        contract -> (String) contract.get("eventName"),
                        contract -> (String) contract.get("topic")
                ));

        assertEquals(WALLET_COMMAND_EVENTS, topicsByEvent.keySet(),
                "wallet command events must all exist in event-catalog");

        topicsByEvent.forEach((eventName, topic) ->
                assertEquals("zero.wallet.cmd.v1", topic,
                        () -> eventName + " must publish on zero.wallet.cmd.v1"));
    }
}
