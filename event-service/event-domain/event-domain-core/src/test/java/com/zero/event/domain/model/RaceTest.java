package com.zero.event.domain.model;

import com.zero.event.domain.event.PoolActivatedEvent;
import com.zero.event.domain.event.RaceCancelledEvent;
import com.zero.event.domain.event.RaceClosedEvent;
import com.zero.event.domain.event.RaceCreatedEvent;
import com.zero.event.domain.event.RaceOpenedEvent;
import com.zero.event.domain.event.RaceResultPublishedEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class RaceTest {

    @Test
    void scheduleRaceEmitsCreationEvent() {
        Race race = Race.schedule(
                UUID.randomUUID(),
                UUID.randomUUID(),
                1,
                OffsetDateTime.of(2025, 3, 10, 8, 0, 0, 0, ZoneOffset.UTC),
                "Singapore Gold Cup",
                "Kranji",
                List.of(Pool.draft(UUID.randomUUID(), "WIN")),
                Instant.parse("2025-02-01T00:00:00Z"),
                LifecycleMetadata.empty()
        );

        List<?> events = race.pullDomainEvents();
        assertThat(events).hasSize(1);
        assertThat(events.getFirst()).isInstanceOf(RaceCreatedEvent.class);
        assertThat(race.status()).isEqualTo(RaceStatus.SCHEDULED);
    }

    @Test
    void openRaceActivatesPoolsAndEmitsEvents() {
        Pool winPool = Pool.draft(UUID.randomUUID(), "WIN");
        Race race = raceWithPool(winPool);
        race.pullDomainEvents(); // clear creation event

        race.open(Instant.parse("2025-02-01T05:00:00Z"), LifecycleMetadata.empty());

        assertThat(race.status()).isEqualTo(RaceStatus.OPEN);
        assertThat(winPool.status()).isEqualTo(PoolStatus.ACTIVE);

        List<?> events = race.pullDomainEvents();
        assertThat(events).hasSize(2);
        assertThat(events.stream().anyMatch(RaceOpenedEvent.class::isInstance)).isTrue();
        assertThat(events.stream().anyMatch(PoolActivatedEvent.class::isInstance)).isTrue();
    }

    @Test
    void closingRaceFromOpenEmitsEvent() {
        Pool pool = Pool.draft(UUID.randomUUID(), "WIN");
        Race race = raceWithPool(pool);
        race.pullDomainEvents();
        race.open(Instant.now(), LifecycleMetadata.empty());
        race.pullDomainEvents();

        race.close(Instant.now(), LifecycleMetadata.empty());

        assertThat(race.status()).isEqualTo(RaceStatus.CLOSED);
        List<?> events = race.pullDomainEvents();
        assertThat(events.stream().anyMatch(RaceClosedEvent.class::isInstance)).isTrue();
        RaceClosedEvent closed = (RaceClosedEvent) events.stream()
                .filter(RaceClosedEvent.class::isInstance)
                .findFirst()
                .orElseThrow();
        assertThat(closed.poolIds()).containsExactly(pool.poolId());
    }

    @Test
    void publishResultMovesRaceToResulted() {
        Race race = raceWithPool(Pool.draft(UUID.randomUUID(), "WIN"));
        race.pullDomainEvents();
        race.open(Instant.now(), LifecycleMetadata.empty());
        race.close(Instant.now(), LifecycleMetadata.empty());
        race.pullDomainEvents();

        RaceResult result = new RaceResult("1-3-6", Instant.parse("2025-02-01T06:05:00Z"), "Stewards", null);
        race.publishResult(result, LifecycleMetadata.empty());

        assertThat(race.status()).isEqualTo(RaceStatus.RESULTED);
        assertThat(race.result()).contains(result);
        assertThat(race.pullDomainEvents().stream().anyMatch(RaceResultPublishedEvent.class::isInstance)).isTrue();
    }

    @Test
    void cancelRaceVoidsPools() {
        Pool pool = Pool.draft(UUID.randomUUID(), "WIN");
        Race race = raceWithPool(pool);
        race.pullDomainEvents();

        race.cancel("Weather", Instant.now(), LifecycleMetadata.empty());

        assertThat(race.status()).isEqualTo(RaceStatus.CANCELLED);
        assertThat(pool.status()).isEqualTo(PoolStatus.VOID);
        assertThat(race.pullDomainEvents().stream().anyMatch(RaceCancelledEvent.class::isInstance)).isTrue();
    }

    @Test
    void cancelAfterResultThrows() {
        Race race = raceWithPool(Pool.draft(UUID.randomUUID(), "WIN"));
        race.pullDomainEvents();
        race.open(Instant.now(), LifecycleMetadata.empty());
        race.close(Instant.now(), LifecycleMetadata.empty());
        race.publishResult(new RaceResult("1-2-3", Instant.now(), "Stewards", null), LifecycleMetadata.empty());

        assertThatExceptionOfType(RaceLifecycleException.class).isThrownBy(() -> race.cancel("Too late", Instant.now(), LifecycleMetadata.empty()));
    }

    private Race raceWithPool(Pool pool) {
        return Race.schedule(
                UUID.randomUUID(),
                UUID.randomUUID(),
                4,
                OffsetDateTime.now(ZoneOffset.UTC).plusHours(1),
                "Feature Meeting",
                "Kranji",
                List.of(pool),
                Instant.now(),
                LifecycleMetadata.empty()
        );
    }
}
