package com.zero.wagering.messaging;

import com.zero.wagering.domain.application.service.PoolAvailabilitySnapshotRepository;
import com.zero.wagering.domain.application.service.PoolAvailabilityStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PoolStateProjectionTest {

    private PoolAvailabilitySnapshotRepository snapshotRepository;
    private PoolStateProjection projection;

    @BeforeEach
    void setUp() {
        snapshotRepository = mock(PoolAvailabilitySnapshotRepository.class);
        projection = new PoolStateProjection(snapshotRepository);
    }

    @Test
    void loadsExistingSnapshotsOnInit() {
        PoolAvailabilityStatus closed = PoolAvailabilityStatus.closed(
                "pool-1",
                "race-1",
                Instant.parse("2025-01-01T00:00:00Z")
        );
        when(snapshotRepository.findAll()).thenReturn(List.of(closed));

        projection.loadSnapshot();

        PoolAvailabilityStatus status = projection.getAvailability("pool-1");
        assertThat(status).isNotNull();
        assertThat(status.acceptingBets()).isFalse();
    }

    @Test
    void markActivePersistsState() {
        when(snapshotRepository.findAll()).thenReturn(List.of());
        projection.loadSnapshot();

        Instant closeAt = Instant.parse("2025-01-01T01:00:00Z");
        projection.markActive("pool-2", "race-1", closeAt);

        verify(snapshotRepository).save(eq(PoolAvailabilityStatus.open("pool-2", "race-1", closeAt)));
    }

    @Test
    void closePoolsForRaceBatchesPersist() {
        Instant closeAt = Instant.parse("2025-01-01T02:00:00Z");
        when(snapshotRepository.findAll()).thenReturn(List.of(
                PoolAvailabilityStatus.open("pool-1", "race-1", closeAt),
                PoolAvailabilityStatus.open("pool-2", "race-2", closeAt)
        ));
        projection.loadSnapshot();
        clearInvocations(snapshotRepository);

        Instant closedAt = Instant.parse("2025-01-01T02:05:00Z");
        projection.closePoolsForRace("race-1", closedAt);

        verify(snapshotRepository).saveAll(eq(List.of(
                PoolAvailabilityStatus.closed("pool-1", "race-1", closedAt)
        )));
        assertThat(projection.getAvailability("pool-1").acceptingBets()).isFalse();
        assertThat(projection.getAvailability("pool-2").acceptingBets()).isTrue();
    }
}
