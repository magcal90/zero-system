package com.zero.settlement.dataaccess;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface MeetingZoneMappingJpaRepository extends JpaRepository<MeetingZoneMappingEntity, String> {

    List<MeetingZoneMappingEntity> findByMeetingCodeIgnoreCaseAndActiveTrue(String meetingCode);
}
