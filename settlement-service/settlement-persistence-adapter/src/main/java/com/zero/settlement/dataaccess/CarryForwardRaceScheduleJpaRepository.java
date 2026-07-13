package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

interface CarryForwardRaceScheduleJpaRepository extends JpaRepository<CarryForwardRaceScheduleEntity, String> {

    List<CarryForwardRaceScheduleEntity> findByMeetingIdAndScheduledStartTimeGreaterThanEqual(
            String meetingId,
            Instant scheduledStartTime);

    List<CarryForwardRaceScheduleEntity> findByZoneCodeIgnoreCaseAndScheduledStartTimeGreaterThanEqual(
            String zoneCode,
            Instant scheduledStartTime);
}
