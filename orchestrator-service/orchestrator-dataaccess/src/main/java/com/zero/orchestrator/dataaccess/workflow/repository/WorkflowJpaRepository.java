package com.zero.orchestrator.dataaccess.workflow.repository;

import com.zero.orchestrator.dataaccess.workflow.entity.WorkflowEntity;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Modifying
    @Query("""
            update WorkflowEntity w
            set w.updatedAt = :claimedAt
            where w.workflowId = :workflowId
              and w.status in :statuses
              and w.updatedAt = :expectedUpdatedAt
              and w.updatedAt < :updatedBefore
            """)
    int claimTimedOutCandidate(@Param("workflowId") UUID workflowId,
                               @Param("statuses") List<WorkflowStatus> statuses,
                               @Param("expectedUpdatedAt") Instant expectedUpdatedAt,
                               @Param("updatedBefore") Instant updatedBefore,
                               @Param("claimedAt") Instant claimedAt);
}
