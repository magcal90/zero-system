package com.zero.tests.contract;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.dataformat.yaml.YAMLFactory;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class EventCatalogCommandTopicOwnershipTest {

    private static final Set<String> WALLET_COMMAND_EVENTS = Set.of(
            "wallet-debit-requested",
            "wallet-credit-requested",
            "wallet-refund-requested"
    );

    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory());

    @Test
    void walletCommandsUseWalletCommandTopic() throws Exception {
        Path catalogPath = Path.of("..", "..", "docs", "contracts", "events", "event-catalog.yaml")
                .toAbsolutePath()
                .normalize();

        Map<String, Object> catalog = yamlMapper.readValue(catalogPath.toFile(), new TypeReference<>() {
        });
        Object contractsRaw = catalog.get("contracts");
        assertThat(contractsRaw).as("event catalog must include contracts").isNotNull();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> contracts = (List<Map<String, Object>>) contractsRaw;

        Map<String, String> topicsByEvent = contracts.stream()
                .filter(contract -> WALLET_COMMAND_EVENTS.contains((String) contract.get("eventName")))
                .collect(Collectors.toMap(
                        contract -> (String) contract.get("eventName"),
                        contract -> (String) contract.get("topic")
                ));

        assertThat(topicsByEvent.keySet()).as("wallet command events must all exist in event-catalog").isEqualTo(WALLET_COMMAND_EVENTS);

        topicsByEvent.forEach((eventName, topic) ->
                assertThat(topic).as(() -> eventName + " must publish on zero.wallet.cmd.v1").isEqualTo("zero.wallet.cmd.v1"));
    }
}
