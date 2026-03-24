package com.zero.orchestrator.domain.model;

import com.zero.common.domain.events.settlement.LegSettlementOutcome;
import com.zero.orchestrator.domain.event.RollBetContinuedEvent;
import com.zero.orchestrator.domain.event.WorkflowCompletedEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkflowTest {

    @Test
    void startWorkflowEmitsFirstContinuation() {
        UUID workflowId = UUID.randomUUID();
        Workflow workflow = Workflow.start(workflowId, UUID.randomUUID(), 3, Instant.parse("2025-02-01T00:00:00Z"));

        assertThat(workflow.pullDomainEvents())
                .hasSize(1)
                .first()
                .isInstanceOf(RollBetContinuedEvent.class);
        assertThat(workflow.status()).isEqualTo(WorkflowStatus.IN_PROGRESS);
    }

    @Test
    void recordingLegAdvancesWorkflow() {
        Workflow workflow = Workflow.start(UUID.randomUUID(), UUID.randomUUID(), 2, Instant.now());
        workflow.pullDomainEvents(); // clear initial event

        workflow.recordLegSettled(1, LegSettlementOutcome.WIN, false, Instant.parse("2025-02-01T01:00:00Z"));
        assertThat(workflow.status()).isEqualTo(WorkflowStatus.WAITING_NEXT_LEG);
        assertThat(workflow.pullDomainEvents())
                .hasSize(1)
                .first()
                .isInstanceOf(RollBetContinuedEvent.class);

        workflow.recordLegSettled(2, LegSettlementOutcome.WIN, true, Instant.parse("2025-02-01T01:05:00Z"));
        assertThat(workflow.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(workflow.pullDomainEvents())
                .hasSize(1)
                .first()
                .isInstanceOf(WorkflowCompletedEvent.class);
    }

    @Test
    void lossOutcomeCompletesWorkflowEvenIfNotFinalLeg() {
        Workflow workflow = Workflow.start(UUID.randomUUID(), UUID.randomUUID(), 4, Instant.parse("2025-02-01T00:00:00Z"));
        workflow.pullDomainEvents();

        workflow.recordLegSettled(1, LegSettlementOutcome.LOSS, false, Instant.parse("2025-02-01T00:10:00Z"));

        assertThat(workflow.status()).isEqualTo(WorkflowStatus.COMPLETED);
        assertThat(workflow.pullDomainEvents())
                .hasSize(1)
                .first()
                .isInstanceOf(WorkflowCompletedEvent.class);
    }

    @Test
    void prematureFinalLegFlagDoesNotCompleteBeforeLastLeg() {
        Workflow workflow = Workflow.start(UUID.randomUUID(), UUID.randomUUID(), 3, Instant.parse("2025-02-01T00:00:00Z"));
        workflow.pullDomainEvents();

        workflow.recordLegSettled(1, LegSettlementOutcome.WIN, true, Instant.parse("2025-02-01T00:10:00Z"));

        assertThat(workflow.status()).isEqualTo(WorkflowStatus.WAITING_NEXT_LEG);
        assertThat(workflow.pullDomainEvents())
                .hasSize(1)
                .first()
                .isInstanceOf(RollBetContinuedEvent.class);
    }

    @Test
    void outOfOrderLegIsRejected() {
        Workflow workflow = Workflow.start(UUID.randomUUID(), UUID.randomUUID(), 3, Instant.parse("2025-02-01T00:00:00Z"));
        workflow.pullDomainEvents();

        assertThatThrownBy(() -> workflow.recordLegSettled(
                2,
                LegSettlementOutcome.WIN,
                false,
                Instant.parse("2025-02-01T00:10:00Z")))
                .isInstanceOf(WorkflowLifecycleException.class)
                .hasMessageContaining("Out-of-order leg settlement");
        assertThat(workflow.currentLeg()).isEqualTo(0);
        assertThat(workflow.status()).isEqualTo(WorkflowStatus.IN_PROGRESS);
    }
}
