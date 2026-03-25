package com.zero.orchestrator.dataaccess.workflow.repository;

import com.zero.orchestrator.dataaccess.workflow.entity.WorkflowEntity;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface WorkflowJpaRepository extends JpaRepository<WorkflowEntity, UUID> {
    List<WorkflowEntity> findByStatus(WorkflowStatus status);

    List<WorkflowEntity> findByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(
            List<WorkflowStatus> statuses,
            Instant updatedAt,
            Pageable pageable
    );
}
