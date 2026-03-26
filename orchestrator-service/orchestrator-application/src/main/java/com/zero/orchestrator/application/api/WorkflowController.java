package com.zero.orchestrator.application.api;

import com.zero.orchestrator.application.api.dto.FailWorkflowRequest;
import com.zero.orchestrator.application.api.dto.LegSettledRequest;
import com.zero.orchestrator.application.api.dto.StartWorkflowRequest;
import com.zero.orchestrator.application.api.dto.WorkflowActionRequest;
import com.zero.orchestrator.application.api.dto.WorkflowResponse;
import com.zero.orchestrator.application.service.WorkflowService;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/workflows")
public class WorkflowController {

    private final WorkflowService workflowService;

    public WorkflowController(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping
    public ResponseEntity<WorkflowResponse> startWorkflow(@Valid @RequestBody StartWorkflowRequest request) {
        Workflow workflow = workflowService.startWorkflow(request.toCommand());
        return ResponseEntity.status(HttpStatus.CREATED).body(WorkflowResponse.from(workflow));
    }

    @PostMapping("/{workflowId}/legs")
    public WorkflowResponse recordLeg(@PathVariable UUID workflowId,
                                      @Valid @RequestBody LegSettledRequest request) {
        Workflow workflow = workflowService.recordLegSettled(request.toCommand(workflowId));
        return WorkflowResponse.from(workflow);
    }

    @PostMapping("/{workflowId}/fail")
    public WorkflowResponse failWorkflow(@PathVariable UUID workflowId,
                                         @Valid @RequestBody FailWorkflowRequest request) {
        Workflow workflow = workflowService.failWorkflow(request.toCommand(workflowId));
        return WorkflowResponse.from(workflow);
    }

    @PostMapping("/{workflowId}/actions/retry")
    public WorkflowResponse retryWorkflow(@PathVariable UUID workflowId,
                                          @RequestBody(required = false) WorkflowActionRequest request) {
        Workflow workflow = workflowService.retryWorkflow(
                workflowId,
                request == null ? null : request.occurredAt()
        );
        return WorkflowResponse.from(workflow);
    }

    @PostMapping("/{workflowId}/actions/abort")
    public WorkflowResponse abortWorkflow(@PathVariable UUID workflowId,
                                          @RequestBody(required = false) WorkflowActionRequest request) {
        Workflow workflow = workflowService.abortWorkflow(
                workflowId,
                request == null ? null : request.reason(),
                request == null ? null : request.occurredAt()
        );
        return WorkflowResponse.from(workflow);
    }

    @PostMapping("/{workflowId}/actions/manual-forward")
    public WorkflowResponse manualForwardWorkflow(@PathVariable UUID workflowId,
                                                  @RequestBody(required = false) WorkflowActionRequest request) {
        Workflow workflow = workflowService.manualForwardWorkflow(
                workflowId,
                request == null ? null : request.occurredAt()
        );
        return WorkflowResponse.from(workflow);
    }

    @GetMapping("/{workflowId}")
    public WorkflowResponse getWorkflow(@PathVariable UUID workflowId) {
        return WorkflowResponse.from(workflowService.getWorkflow(workflowId));
    }

    @GetMapping
    public List<WorkflowResponse> listByStatus(@RequestParam(name = "status", required = false) WorkflowStatus status) {
        List<Workflow> workflows = status == null
                ? workflowService.listByStatus(WorkflowStatus.IN_PROGRESS)
                : workflowService.listByStatus(status);
        return workflows.stream().map(WorkflowResponse::from).toList();
    }
}
