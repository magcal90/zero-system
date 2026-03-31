package com.zero.orchestrator.application.api;

import tools.jackson.databind.ObjectMapper;
import com.zero.orchestrator.application.api.dto.StartWorkflowRequest;
import com.zero.orchestrator.application.service.WorkflowService;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class WorkflowControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();

    @Mock
    private WorkflowService workflowService;

    @BeforeEach
    void setUp() {
        WorkflowController controller = new WorkflowController(workflowService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void startsWorkflow() throws Exception {
        UUID workflowId = UUID.randomUUID();
        Workflow workflow = Workflow.start(workflowId, UUID.randomUUID(), 2, Instant.now());
        workflow.pullDomainEvents();
        when(workflowService.startWorkflow(any())).thenReturn(workflow);

        StartWorkflowRequest request = new StartWorkflowRequest(workflowId, workflow.betId(), 2, Instant.now());

        mockMvc.perform(post("/api/v1/workflows")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.workflowId").value(workflowId.toString()));
    }

    @Test
    void listsWorkflows() throws Exception {
        Workflow workflow = Workflow.start(UUID.randomUUID(), UUID.randomUUID(), 2, Instant.now());
        workflow.pullDomainEvents();
        when(workflowService.listByStatus(any())).thenReturn(List.of(workflow));

        mockMvc.perform(get("/api/v1/workflows")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value(WorkflowStatus.IN_PROGRESS.name()));
    }

    @Test
    void retriesWorkflow() throws Exception {
        UUID workflowId = UUID.randomUUID();
        Workflow workflow = Workflow.restore(
                workflowId,
                UUID.randomUUID(),
                2,
                1,
                WorkflowStatus.WAITING_NEXT_LEG,
                Instant.now(),
                Instant.now(),
                null
        );
        when(workflowService.retryWorkflow(any(), any())).thenReturn(workflow);

        mockMvc.perform(post("/api/v1/workflows/{workflowId}/actions/retry", workflowId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"occurredAt\":\"2026-03-26T00:00:00Z\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowId").value(workflowId.toString()));
    }

    @Test
    void abortsWorkflow() throws Exception {
        UUID workflowId = UUID.randomUUID();
        Workflow workflow = Workflow.restore(
                workflowId,
                UUID.randomUUID(),
                2,
                1,
                WorkflowStatus.FAILED,
                Instant.now(),
                Instant.now(),
                "MANUAL_ABORT"
        );
        when(workflowService.abortWorkflow(any(), any(), any())).thenReturn(workflow);

        mockMvc.perform(post("/api/v1/workflows/{workflowId}/actions/abort", workflowId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"MANUAL_ABORT\",\"occurredAt\":\"2026-03-26T00:00:00Z\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowId").value(workflowId.toString()));
    }

    @Test
    void manuallyForwardsWorkflow() throws Exception {
        UUID workflowId = UUID.randomUUID();
        Workflow workflow = Workflow.restore(
                workflowId,
                UUID.randomUUID(),
                3,
                1,
                WorkflowStatus.WAITING_NEXT_LEG,
                Instant.now(),
                Instant.now(),
                "MANUAL_FORWARD"
        );
        when(workflowService.manualForwardWorkflow(any(), any())).thenReturn(workflow);

        mockMvc.perform(post("/api/v1/workflows/{workflowId}/actions/manual-forward", workflowId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"occurredAt\":\"2026-03-26T00:00:00Z\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workflowId").value(workflowId.toString()));
    }
}
