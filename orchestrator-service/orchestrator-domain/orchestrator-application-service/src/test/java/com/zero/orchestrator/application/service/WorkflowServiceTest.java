package com.zero.orchestrator.application.service;

import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.orchestrator.application.port.in.command.LegSettledCommand;
import com.zero.orchestrator.application.port.in.command.StartWorkflowCommand;
import com.zero.orchestrator.application.port.output.WorkflowEventPublisher;
import com.zero.orchestrator.domain.event.WorkflowDomainEvent;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowLifecycleException;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import com.zero.orchestrator.domain.spi.WorkflowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkflowServiceTest {

    private InMemoryWorkflowRepository repository;
    private RecordingEventPublisher publisher;
    private WorkflowService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryWorkflowRepository();
        publisher = new RecordingEventPublisher();
        service = new WorkflowService(repository, publisher);
    }

    @Test
    void startsAndAdvancesWorkflow() {
        UUID workflowId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        service.startWorkflow(new StartWorkflowCommand(workflowId, betId, 2, Instant.parse("2025-02-01T00:00:00Z")));

        assertThat(publisher.events).isNotEmpty();
        publisher.events.clear();

        service.recordLegSettled(new LegSettledCommand(workflowId, betId, 1, LegSettlementOutcome.WIN, true, Instant.parse("2025-02-01T00:10:00Z")));
        assertThat(publisher.events).hasSize(1);
        Workflow inProgress = repository.store.get(workflowId);
        assertThat(inProgress.status()).isEqualTo(WorkflowStatus.WAITING_NEXT_LEG);

        service.recordLegSettled(new LegSettledCommand(workflowId, betId, 2, LegSettlementOutcome.WIN, true, Instant.parse("2025-02-01T00:20:00Z")));
        Workflow workflow = repository.store.get(workflowId);
        assertThat(workflow.status()).isEqualTo(WorkflowStatus.COMPLETED);
    }

    @Test
    void duplicateStartWithSameContractIsIgnored() {
        UUID workflowId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2025-02-01T00:00:00Z");

        service.startWorkflow(new StartWorkflowCommand(workflowId, betId, 2, occurredAt));
        assertThat(publisher.events).hasSize(1);

        publisher.events.clear();
        service.startWorkflow(new StartWorkflowCommand(workflowId, betId, 2, occurredAt.plusSeconds(30)));

        assertThat(publisher.events).isEmpty();
        Workflow workflow = repository.findById(workflowId).orElseThrow();
        assertThat(workflow.betId()).isEqualTo(betId);
        assertThat(workflow.totalLegs()).isEqualTo(2);
    }

    @Test
    void duplicateStartWithDifferentContractFails() {
        UUID workflowId = UUID.randomUUID();
        service.startWorkflow(new StartWorkflowCommand(workflowId, UUID.randomUUID(), 2, Instant.parse("2025-02-01T00:00:00Z")));

        assertThatThrownBy(() -> service.startWorkflow(
                new StartWorkflowCommand(workflowId, UUID.randomUUID(), 3, Instant.parse("2025-02-01T00:05:00Z"))))
                .isInstanceOf(WorkflowLifecycleException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void duplicateLegSettledIsIdempotent() {
        UUID workflowId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        service.startWorkflow(new StartWorkflowCommand(workflowId, betId, 2, Instant.parse("2025-02-01T00:00:00Z")));
        publisher.events.clear();

        service.recordLegSettled(new LegSettledCommand(workflowId, betId, 1, LegSettlementOutcome.WIN, false, Instant.parse("2025-02-01T00:10:00Z")));
        assertThat(publisher.events).hasSize(1);
        publisher.events.clear();

        service.recordLegSettled(new LegSettledCommand(workflowId, betId, 1, LegSettlementOutcome.WIN, false, Instant.parse("2025-02-01T00:11:00Z")));
        assertThat(publisher.events).isEmpty();
        Workflow workflow = repository.findById(workflowId).orElseThrow();
        assertThat(workflow.currentLeg()).isEqualTo(1);
    }

    @Test
    void outOfOrderLegSettledFails() {
        UUID workflowId = UUID.randomUUID();
        UUID betId = UUID.randomUUID();
        service.startWorkflow(new StartWorkflowCommand(workflowId, betId, 3, Instant.parse("2025-02-01T00:00:00Z")));
        publisher.events.clear();

        assertThatThrownBy(() -> service.recordLegSettled(
                new LegSettledCommand(workflowId, betId, 2, LegSettlementOutcome.WIN, false, Instant.parse("2025-02-01T00:10:00Z"))))
                .isInstanceOf(WorkflowLifecycleException.class)
                .hasMessageContaining("Out-of-order leg settlement");
        assertThat(publisher.events).isEmpty();
        Workflow workflow = repository.findById(workflowId).orElseThrow();
        assertThat(workflow.currentLeg()).isEqualTo(0);
        assertThat(workflow.status()).isEqualTo(WorkflowStatus.IN_PROGRESS);
    }

    @Test
    void reconcileTimedOutWorkflowsMarksOnlyStaleActiveWorkflowsAsFailed() {
        Instant now = Instant.parse("2025-02-01T01:00:00Z");
        UUID staleId = UUID.randomUUID();
        UUID freshId = UUID.randomUUID();
        UUID completedId = UUID.randomUUID();

        repository.save(Workflow.restore(
                staleId,
                UUID.randomUUID(),
                3,
                1,
                WorkflowStatus.WAITING_NEXT_LEG,
                now.minusSeconds(3600),
                now.minusSeconds(1800),
                null
        ));
        repository.save(Workflow.restore(
                freshId,
                UUID.randomUUID(),
                3,
                1,
                WorkflowStatus.WAITING_NEXT_LEG,
                now.minusSeconds(600),
                now.minusSeconds(10),
                null
        ));
        repository.save(Workflow.restore(
                completedId,
                UUID.randomUUID(),
                2,
                2,
                WorkflowStatus.COMPLETED,
                now.minusSeconds(3600),
                now.minusSeconds(1800),
                null
        ));
        publisher.events.clear();

        int reconciled = service.reconcileTimedOutWorkflows(Duration.ofMinutes(5), 10, now);

        assertThat(reconciled).isEqualTo(1);
        assertThat(repository.findById(staleId).orElseThrow().status()).isEqualTo(WorkflowStatus.FAILED);
        assertThat(repository.findById(staleId).orElseThrow().failureReason()).isEqualTo("TIMEOUT_WAITING_NEXT_LEG");
        assertThat(repository.findById(freshId).orElseThrow().status()).isEqualTo(WorkflowStatus.WAITING_NEXT_LEG);
        assertThat(repository.findById(completedId).orElseThrow().status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(publisher.events)
                .hasSize(1)
                .allMatch(event -> event.getClass().getSimpleName().equals("WorkflowFailedEvent"));
    }

    @Test
    void reconcileTimedOutWorkflowsSkipsWhenClaimIsLost() {
        Instant now = Instant.parse("2025-02-01T01:00:00Z");
        UUID staleId = UUID.randomUUID();

        repository.save(Workflow.restore(
                staleId,
                UUID.randomUUID(),
                3,
                1,
                WorkflowStatus.WAITING_NEXT_LEG,
                now.minusSeconds(3600),
                now.minusSeconds(1800),
                null
        ));
        repository.denyClaim(staleId);
        publisher.events.clear();

        int reconciled = service.reconcileTimedOutWorkflows(Duration.ofMinutes(5), 10, now);

        assertThat(reconciled).isEqualTo(0);
        assertThat(repository.findById(staleId).orElseThrow().status()).isEqualTo(WorkflowStatus.WAITING_NEXT_LEG);
        assertThat(publisher.events).isEmpty();
    }

    @Test
    void retriesFailedWorkflowIntoWaitingState() {
        Instant now = Instant.parse("2025-02-01T01:00:00Z");
        UUID workflowId = UUID.randomUUID();
        Workflow failed = Workflow.restore(
                workflowId,
                UUID.randomUUID(),
                3,
                1,
                WorkflowStatus.FAILED,
                now.minusSeconds(600),
                now.minusSeconds(300),
                "TIMEOUT_WAITING_NEXT_LEG"
        );
        repository.save(failed);
        publisher.events.clear();

        Workflow retried = service.retryWorkflow(workflowId, now);

        assertThat(retried.status()).isEqualTo(WorkflowStatus.WAITING_NEXT_LEG);
        assertThat(retried.failureReason()).isNull();
        assertThat(publisher.events).isEmpty();
    }

    @Test
    void manualForwardEmitsContinuationEvent() {
        Instant now = Instant.parse("2025-02-01T01:00:00Z");
        UUID workflowId = UUID.randomUUID();
        Workflow failed = Workflow.restore(
                workflowId,
                UUID.randomUUID(),
                3,
                1,
                WorkflowStatus.FAILED,
                now.minusSeconds(600),
                now.minusSeconds(300),
                "TIMEOUT_WAITING_NEXT_LEG"
        );
        repository.save(failed);
        publisher.events.clear();

        Workflow forwarded = service.manualForwardWorkflow(workflowId, now);

        assertThat(forwarded.status()).isEqualTo(WorkflowStatus.WAITING_NEXT_LEG);
        assertThat(forwarded.failureReason()).isEqualTo("MANUAL_FORWARD");
        assertThat(publisher.events)
                .hasSize(1)
                .allMatch(event -> event.getClass().getSimpleName().equals("RollBetContinuedEvent"));
    }

    @Test
    void abortWorkflowMarksFailedWithManualReason() {
        Instant now = Instant.parse("2025-02-01T01:00:00Z");
        UUID workflowId = UUID.randomUUID();
        Workflow inProgress = Workflow.restore(
                workflowId,
                UUID.randomUUID(),
                3,
                1,
                WorkflowStatus.WAITING_NEXT_LEG,
                now.minusSeconds(600),
                now.minusSeconds(300),
                null
        );
        repository.save(inProgress);
        publisher.events.clear();

        Workflow aborted = service.abortWorkflow(workflowId, "MANUAL_ABORT", now);

        assertThat(aborted.status()).isEqualTo(WorkflowStatus.FAILED);
        assertThat(aborted.failureReason()).isEqualTo("MANUAL_ABORT");
        assertThat(publisher.events)
                .hasSize(1)
                .allMatch(event -> event.getClass().getSimpleName().equals("WorkflowFailedEvent"));
    }

    private static final class InMemoryWorkflowRepository implements WorkflowRepository {
        private final Map<UUID, Workflow> store = new HashMap<>();
        private final Set<UUID> denyClaims = new HashSet<>();

        @Override
        public Workflow save(Workflow workflow) {
            store.put(workflow.workflowId(), workflow);
            return workflow;
        }

        @Override
        public Optional<Workflow> findById(UUID workflowId) {
            return Optional.ofNullable(store.get(workflowId));
        }

        @Override
        public List<Workflow> findByStatus(WorkflowStatus status) {
            return store.values().stream()
                    .filter(workflow -> workflow.status() == status)
                    .toList();
        }

        @Override
        public List<Workflow> findTimedOutCandidates(Instant updatedBefore, int maxWorkflows) {
            return store.values().stream()
                    .filter(workflow -> workflow.updatedAt().isBefore(updatedBefore))
                    .sorted((left, right) -> left.updatedAt().compareTo(right.updatedAt()))
                    .limit(Math.max(1, maxWorkflows))
                    .toList();
        }

        @Override
        public boolean claimTimedOutCandidate(UUID workflowId,
                                              Instant expectedUpdatedAt,
                                              Instant updatedBefore,
                                              Instant claimedAt) {
            if (denyClaims.contains(workflowId)) {
                return false;
            }
            Workflow current = store.get(workflowId);
            if (current == null) {
                return false;
            }
            if (current.status() != WorkflowStatus.IN_PROGRESS && current.status() != WorkflowStatus.WAITING_NEXT_LEG) {
                return false;
            }
            if (!current.updatedAt().equals(expectedUpdatedAt)) {
                return false;
            }
            if (!current.updatedAt().isBefore(updatedBefore)) {
                return false;
            }
            store.put(workflowId, Workflow.restore(
                    current.workflowId(),
                    current.betId(),
                    current.totalLegs(),
                    current.currentLeg(),
                    current.status(),
                    current.createdAt(),
                    claimedAt,
                    current.failureReason()
            ));
            return true;
        }

        void denyClaim(UUID workflowId) {
            denyClaims.add(workflowId);
        }
    }

    private static final class RecordingEventPublisher implements WorkflowEventPublisher {
        private final List<WorkflowDomainEvent> events = new ArrayList<>();

        @Override
        public void publishAll(List<WorkflowDomainEvent> events) {
            this.events.addAll(events);
        }
    }
}
