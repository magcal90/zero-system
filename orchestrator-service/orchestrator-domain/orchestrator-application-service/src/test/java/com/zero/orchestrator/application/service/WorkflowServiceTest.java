package com.zero.orchestrator.application.service;

import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.orchestrator.application.port.in.command.LegSettledCommand;
import com.zero.orchestrator.application.port.in.command.StartWorkflowCommand;
import com.zero.orchestrator.application.port.out.WorkflowEventPublisher;
import com.zero.orchestrator.domain.event.WorkflowDomainEvent;
import com.zero.orchestrator.domain.model.Workflow;
import com.zero.orchestrator.domain.model.WorkflowLifecycleException;
import com.zero.orchestrator.domain.model.WorkflowStatus;
import com.zero.orchestrator.domain.spi.WorkflowRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

    private static final class InMemoryWorkflowRepository implements WorkflowRepository {
        private final Map<UUID, Workflow> store = new HashMap<>();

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
    }

    private static final class RecordingEventPublisher implements WorkflowEventPublisher {
        private final List<WorkflowDomainEvent> events = new ArrayList<>();

        @Override
        public void publishAll(List<WorkflowDomainEvent> events) {
            this.events.addAll(events);
        }
    }
}
