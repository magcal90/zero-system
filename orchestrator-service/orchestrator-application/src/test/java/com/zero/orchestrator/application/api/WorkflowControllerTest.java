package com.zero.orchestrator.application.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.orchestrator.application.api.dto.StartWorkflowRequest;
import com.zero.orchestrator.application.service.WorkflowService;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WorkflowController.class)
class WorkflowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private WorkflowService workflowService;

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
}
