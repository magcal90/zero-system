package com.zero.wagering.application.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.application.kafka.KafkaTopics;
import com.zero.wagering.application.support.TestKafkaConfig;
import com.zero.wagering.application.WageringApplication;
import com.zero.wagering.application.support.TestKafkaConfig.RecordingKafkaEventPublisher;
import com.zero.wagering.domain.application.service.TicketRepository;
import com.zero.wagering.domain.application.service.WageringTicket;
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
    private RecordingKafkaEventPublisher recordingKafkaEventPublisher;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        recordingKafkaEventPublisher.clear();
    }

    @Test
    void placeBetPersistsTicketAndPublishesEvent() throws Exception {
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
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.rejectedCount").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.path("acceptedBets")).hasSize(1);

        Optional<WageringTicket> maybeTicket = ticketRepository.findByTicketId("ticket-rest-1");
        assertThat(maybeTicket).isPresent();
        WageringTicket ticket = maybeTicket.orElseThrow();
        assertThat(ticket.acceptedBets()).hasSize(1);
        assertThat(ticket.acceptedBets().get(0).totalStake()).isEqualByComparingTo(BigDecimal.TEN);
        assertThat(ticket.status().name()).isEqualTo("ACCEPTED");
        assertThat(ticket.acceptedCount()).isEqualTo(1);
        assertThat(ticket.rejectedCount()).isZero();

        assertThat(recordingKafkaEventPublisher.topics()).contains(KafkaTopics.BET_EVENTS);
        assertThat(recordingKafkaEventPublisher.envelopes()).isNotEmpty();
    }
}
