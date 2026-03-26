package com.zero.orchestrator.domain.spi;

import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowRepository {

    Workflow save(Workflow workflow);

    Optional<Workflow> findById(UUID workflowId);

    List<Workflow> findByStatus(WorkflowStatus status);

    List<Workflow> findTimedOutCandidates(Instant updatedBefore, int maxWorkflows);

    boolean claimTimedOutCandidate(UUID workflowId,
                                   Instant expectedUpdatedAt,
                                   Instant updatedBefore,
                                   Instant claimedAt);
}
