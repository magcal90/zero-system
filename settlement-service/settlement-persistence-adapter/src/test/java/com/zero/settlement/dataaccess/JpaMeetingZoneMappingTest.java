package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.MeetingZoneMapping;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.IncorrectResultSizeDataAccessException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(JpaMeetingZoneMapping.class)
class JpaMeetingZoneMappingTest {

    @Autowired
    private MeetingZoneMapping mapping;

    @Autowired
    private MeetingZoneMappingJpaRepository jpaRepository;

    @SpringBootApplication
    static class JpaFixtureApplication {
    }

    @Test
    void resolvesCurrentHistoricalAndOpenEndedMappings() {
        save(map("perth-old", "PERTH", "OLD_AUSTRALIA", "2025-01-01T00:00:00Z", "2026-01-01T00:00:00Z", true));
        save(map("perth-current", "PERTH", "AUSTRALIA", "2026-01-01T00:00:00Z", null, true));

        assertThat(mapping.findZoneForMeeting("PERTH", Instant.parse("2025-07-01T00:00:00Z")))
                .contains("OLD_AUSTRALIA");
        assertThat(mapping.findZoneForMeeting("PERTH", Instant.parse("2026-07-01T00:00:00Z")))
                .contains("AUSTRALIA");
    }

    @Test
    void respectsEffectiveDateBoundaries() {
        save(map("boundary-old", "MELBOURNE", "OLD_AUSTRALIA", "2025-01-01T00:00:00Z", "2026-01-01T00:00:00Z", true));
        save(map("boundary-new", "MELBOURNE", "AUSTRALIA", "2026-01-01T00:00:00Z", null, true));

        assertThat(mapping.findZoneForMeeting("MELBOURNE", Instant.parse("2026-01-01T00:00:00Z")))
                .contains("AUSTRALIA");
        assertThat(mapping.findZoneForMeeting("MELBOURNE", Instant.parse("2025-12-31T23:59:59Z")))
                .contains("OLD_AUSTRALIA");
    }

    @Test
    void returnsUnmappedForUnknownInactiveOrExpiredMapping() {
        save(map("inactive", "PENANG", "MALAYSIA", "2026-01-01T00:00:00Z", null, false));
        save(map("expired", "SELANGOR", "MALAYSIA", "2025-01-01T00:00:00Z", "2025-12-31T00:00:00Z", true));

        assertThat(mapping.findZoneForMeeting("UNKNOWN", Instant.parse("2026-07-01T00:00:00Z"))).isEmpty();
        assertThat(mapping.findZoneForMeeting("PENANG", Instant.parse("2026-07-01T00:00:00Z"))).isEmpty();
        assertThat(mapping.findZoneForMeeting("SELANGOR", Instant.parse("2026-07-01T00:00:00Z"))).isEmpty();
    }

    @Test
    void detectsAmbiguousOverlappingActiveMappings() {
        save(map("overlap-1", "PERAK", "MALAYSIA", "2026-01-01T00:00:00Z", null, true));
        save(map("overlap-2", "PERAK", "OTHER", "2026-06-01T00:00:00Z", null, true));

        assertThatThrownBy(() -> mapping.findZoneForMeeting("PERAK", Instant.parse("2026-07-01T00:00:00Z")))
                .isInstanceOf(IncorrectResultSizeDataAccessException.class);
    }

    private void save(MeetingZoneMappingEntity entity) {
        jpaRepository.save(entity);
    }

    private MeetingZoneMappingEntity map(String id,
                                         String meetingCode,
                                         String zoneCode,
                                         String effectiveFrom,
                                         String effectiveTo,
                                         boolean active) {
        return new MeetingZoneMappingEntity(
                id,
                meetingCode,
                zoneCode,
                Instant.parse(effectiveFrom),
                effectiveTo == null ? null : Instant.parse(effectiveTo),
                active,
                Instant.parse("2026-07-13T00:00:00Z"),
                Instant.parse("2026-07-13T00:00:00Z")
        );
    }
}
