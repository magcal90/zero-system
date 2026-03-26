package com.zero.orchestrator.dataaccess.workflow.adapter;

import com.zero.orchestrator.dataaccess.workflow.entity.WorkflowEntity;
import com.zero.orchestrator.dataaccess.workflow.mapper.WorkflowDataAccessMapper;
import com.zero.orchestrator.dataaccess.workflow.repository.WorkflowJpaRepository;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import com.zero.orchestrator.domain.spi.WorkflowRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class WorkflowRepositoryAdapter implements WorkflowRepository {

    private final WorkflowJpaRepository jpaRepository;
    private final WorkflowDataAccessMapper mapper;

    public WorkflowRepositoryAdapter(WorkflowJpaRepository jpaRepository,
                                     WorkflowDataAccessMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public Workflow save(Workflow workflow) {
        WorkflowEntity entity = mapper.toEntity(workflow);
        WorkflowEntity persisted = jpaRepository.save(entity);
        return mapper.toDomain(persisted);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Workflow> findById(UUID workflowId) {
        return jpaRepository.findById(workflowId).map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Workflow> findByStatus(WorkflowStatus status) {
        return jpaRepository.findByStatus(status).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Workflow> findTimedOutCandidates(Instant updatedBefore, int maxWorkflows) {
        int boundedMax = Math.max(1, maxWorkflows);
        List<WorkflowStatus> activeStatuses = List.of(WorkflowStatus.IN_PROGRESS, WorkflowStatus.WAITING_NEXT_LEG);
        return jpaRepository.findByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(
                        activeStatuses,
                        updatedBefore,
                        PageRequest.of(0, boundedMax))
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public boolean claimTimedOutCandidate(UUID workflowId,
                                          Instant expectedUpdatedAt,
                                          Instant updatedBefore,
                                          Instant claimedAt) {
        List<WorkflowStatus> activeStatuses = List.of(WorkflowStatus.IN_PROGRESS, WorkflowStatus.WAITING_NEXT_LEG);
        return jpaRepository.claimTimedOutCandidate(
                workflowId,
                activeStatuses,
                expectedUpdatedAt,
                updatedBefore,
                claimedAt) == 1;
    }
}
