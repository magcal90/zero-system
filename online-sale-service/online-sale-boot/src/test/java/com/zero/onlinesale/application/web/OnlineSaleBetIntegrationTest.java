package com.zero.onlinesale.application.web;

import com.zero.common.application.kafka.KafkaTopics;
import com.zero.common.dataaccess.outbox.OutboxEventEntity;
import com.zero.common.dataaccess.outbox.OutboxEventRepository;
import com.zero.onlinesale.boot.OnlineSaleBootApplication;
import com.zero.onlinesale.dataaccess.OnlineSaleBetEntity;
import com.zero.onlinesale.dataaccess.OnlineSaleBetJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = OnlineSaleBootApplication.class,
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "spring.cloud.bus.enabled=false",
                "spring.cloud.discovery.enabled=false"
        }
)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class OnlineSaleBetIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private OnlineSaleBetJpaRepository onlineSaleBetJpaRepository;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Test
    void placeOnlineBetPersistsBetAndOutboxEvent() throws Exception {
        String payload = """
                {
                  "requestId": "sale-req-1",
                  "customerId": "acct-int-1",
                  "meetingId": "SHA-TIN-2026-04-22",
                  "raceNo": 3,
                  "betType": "WIN",
                  "amount": 120.50,
                  "currency": "HKD",
                  "selections": [7]
                }
                """;

        String responseBody = mockMvc.perform(post("/api/v1/online-sales/bets")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saleId").isNotEmpty())
                .andExpect(jsonPath("$.requestId").value("sale-req-1"))
                .andExpect(jsonPath("$.correlationId").value("sale-req-1"))
                .andExpect(jsonPath("$.customerId").value("acct-int-1"))
                .andExpect(jsonPath("$.meetingId").value("SHA-TIN-2026-04-22"))
                .andExpect(jsonPath("$.raceNo").value(3))
                .andExpect(jsonPath("$.betType").value("WIN"))
                .andExpect(jsonPath("$.amount").value(120.50))
                .andExpect(jsonPath("$.currency").value("HKD"))
                .andExpect(jsonPath("$.selections[0]").value(7))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.acceptedAt").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String saleId = com.jayway.jsonpath.JsonPath.parse(responseBody).read("$.saleId");

        mockMvc.perform(get("/api/v1/online-sales/bets/{saleId}", saleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saleId").value(saleId))
                .andExpect(jsonPath("$.requestId").value("sale-req-1"))
                .andExpect(jsonPath("$.correlationId").value("sale-req-1"))
                .andExpect(jsonPath("$.customerId").value("acct-int-1"))
                .andExpect(jsonPath("$.meetingId").value("SHA-TIN-2026-04-22"))
                .andExpect(jsonPath("$.currency").value("HKD"));

        List<OnlineSaleBetEntity> bets = onlineSaleBetJpaRepository.findAll();
        assertThat(bets).hasSize(1);
        OnlineSaleBetEntity savedBet = bets.getFirst();
        assertThat(savedBet.getCustomerId()).isEqualTo("acct-int-1");
        assertThat(savedBet.getMeetingId()).isEqualTo("SHA-TIN-2026-04-22");
        assertThat(savedBet.getRaceNo()).isEqualTo(3);
        assertThat(savedBet.getRequestId()).isEqualTo("sale-req-1");
        assertThat(savedBet.getCorrelationId()).isEqualTo("sale-req-1");
        assertThat(savedBet.getBetType()).isEqualTo("WIN");
        assertThat(savedBet.getAmount()).isEqualByComparingTo("120.50");
        assertThat(savedBet.getCurrency()).isEqualTo("HKD");
        assertThat(savedBet.getSelections()).isEqualTo("7");
        assertThat(savedBet.getAcceptedAt()).isNotNull();

        OutboxEventEntity outboxEvent = outboxEventRepository.findTopByOrderByCreatedAtDesc().orElseThrow();
        assertThat(outboxEvent.getAggregateType()).isEqualTo("online-sale");
        assertThat(outboxEvent.getTopic()).isEqualTo(KafkaTopics.WAGERING_COMMANDS);
        assertThat(outboxEvent.getEventType()).isEqualTo("online-sale.bet-placement-requested.v1");
        assertThat(outboxEvent.getPayload()).contains("\"correlationId\":\"sale-req-1\"");
        assertThat(outboxEvent.getPayload()).contains("\"customerId\":\"acct-int-1\"");
        assertThat(outboxEvent.getPayload()).contains("\"meetingId\":\"SHA-TIN-2026-04-22\"");
        assertThat(outboxEvent.getPayload()).contains("\"currency\":\"HKD\"");
        assertThat(outboxEvent.getPayload()).contains("\"requestId\":\"sale-req-1\"");

        mockMvc.perform(get("/api/v1/online-sales/traces/{correlationId}", "sale-req-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value("sale-req-1"))
                .andExpect(jsonPath("$.correlationId").value("sale-req-1"))
                .andExpect(jsonPath("$.customerId").value("acct-int-1"));
    }

    @Test
    void duplicateRequestIdDoesNotCreateDuplicateRecordOrOutboxEvent() throws Exception {
        String payload = """
                {
                  "requestId": "sale-req-dup-1",
                  "customerId": "acct-int-dup-1",
                  "meetingId": "SHA-TIN-2026-04-22",
                  "raceNo": 4,
                  "betType": "WIN",
                  "amount": 88.80,
                  "currency": "HKD",
                  "selections": [9]
                }
                """;

        String firstResponse = mockMvc.perform(post("/api/v1/online-sales/bets")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value("sale-req-dup-1"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String secondResponse = mockMvc.perform(post("/api/v1/online-sales/bets")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value("sale-req-dup-1"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String firstSaleId = com.jayway.jsonpath.JsonPath.parse(firstResponse).read("$.saleId");
        String secondSaleId = com.jayway.jsonpath.JsonPath.parse(secondResponse).read("$.saleId");
        assertThat(secondSaleId).isEqualTo(firstSaleId);

        assertThat(onlineSaleBetJpaRepository.findAll()).hasSize(1);
        assertThat(outboxEventRepository.findAll()).hasSize(1);
    }

    @Test
    void requestIdHeaderIsUsedWhenBodyRequestIdIsMissing() throws Exception {
        String payload = """
                {
                  "customerId": "acct-int-hdr-1",
                  "meetingId": "SHA-TIN-2026-04-22",
                  "raceNo": 7,
                  "betType": "WIN",
                  "amount": 33.30,
                  "currency": "HKD",
                  "selections": [2]
                }
                """;

        mockMvc.perform(post("/api/v1/online-sales/bets")
                        .header("X-Request-Id", "sale-req-header-1")
                        .contentType("application/json")
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value("sale-req-header-1"))
                .andExpect(jsonPath("$.correlationId").value("sale-req-header-1"))
                .andExpect(jsonPath("$.customerId").value("acct-int-hdr-1"));

        List<OnlineSaleBetEntity> bets = onlineSaleBetJpaRepository.findAll();
        assertThat(bets).hasSize(1);
        assertThat(bets.getFirst().getRequestId()).isEqualTo("sale-req-header-1");
        assertThat(bets.getFirst().getCorrelationId()).isEqualTo("sale-req-header-1");
    }

    @Test
    void invalidSaleIdReturnsStructuredBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/online-sales/bets/{saleId}", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Invalid value for parameter 'saleId'"));
    }
}
