package com.zero.wagering.application.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.wagering.application.support.TestKafkaConfig;
import com.zero.wagering.application.WageringApplication;
import com.zero.wagering.application.support.TestKafkaConfig.RecordingKafkaEventPublisher;
import com.zero.wagering.domain.application.service.BetPlacementSaga;
import com.zero.wagering.domain.application.service.BetPlacementSagaRepository;
import com.zero.wagering.domain.application.service.BetPlacementSagaStatus;
import com.zero.wagering.domain.application.service.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = WageringApplication.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Import(TestKafkaConfig.class)
@Transactional
class WageringRestIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private BetPlacementSagaRepository sagaRepository;

    @Autowired
    private RecordingKafkaEventPublisher recordingKafkaEventPublisher;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        recordingKafkaEventPublisher.clear();
    }

    @Test
    void placeBetCreatesPendingSagaAndEmitsEvents() throws Exception {
        String payload = """
                {
                  "ticketId": "ticket-rest-1",
                  "requestId": "req-rest-1",
                  "correlationId": "corr-rest-1",
                  "accountId": "acct-rest-1",
                  "channel": "ONLINE_APP",
                  "currency": "HKD",
                  "bets": [
                    {
                      "betId": "bet-rest-1",
                      "poolId": "WIN",
                      "stakeFraction": 1,
                      "baseStake": 10,
                      "combinationsCount": 1,
                      "totalStake": 10,
                      "selection": {
                        "poolType": "WIN",
                        "selectionFormat": "SIMPLE",
                        "placeMasks": [1],
                        "metadata": {
                          "runner": "1"
                        }
                      }
                    }
                  ]
                }
                """;

        String responseBody = mockMvc.perform(post("/api/v1/wagering/tickets")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").value("ticket-rest-1"))
                .andExpect(jsonPath("$.correlationId").value("corr-rest-1"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.acceptedCount").value(0))
                .andExpect(jsonPath("$.rejectedCount").value(0))
                .andExpect(jsonPath("$.acceptedBets").isEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.path("acceptedBets").size()).isZero();

        assertThat(ticketRepository.findByTicketId("ticket-rest-1")).isEmpty();

        Optional<BetPlacementSaga> maybeSaga = sagaRepository.findByRequestId("req-rest-1");
        assertThat(maybeSaga).isPresent();
        BetPlacementSaga saga = maybeSaga.orElseThrow();
        assertThat(saga.status()).isEqualTo(BetPlacementSagaStatus.DEBIT_REQUESTED);
        assertThat(saga.betDescriptors()).hasSize(1);
        assertThat(saga.totalStake()).isEqualByComparingTo(BigDecimal.TEN);

        assertThat(recordingKafkaEventPublisher.topics()).contains(KafkaTopics.BET_EVENTS, KafkaTopics.WALLET_EVENTS);
        assertThat(recordingKafkaEventPublisher.envelopes()).isNotEmpty();
    }
}
