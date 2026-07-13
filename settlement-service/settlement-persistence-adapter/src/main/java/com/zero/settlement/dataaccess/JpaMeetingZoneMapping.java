package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.application.service.carryforward.MeetingZoneMapping;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
class JpaMeetingZoneMapping implements MeetingZoneMapping {

    private final MeetingZoneMappingJpaRepository repository;

    JpaMeetingZoneMapping(MeetingZoneMappingJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<String> findZoneForMeeting(String meetingCode, Instant effectiveAt) {
        List<MeetingZoneMappingEntity> matches = repository.findByMeetingCodeIgnoreCaseAndActiveTrue(meetingCode)
                .stream()
                .filter(mapping -> isEffective(mapping, effectiveAt))
                .sorted(Comparator.comparing(MeetingZoneMappingEntity::getEffectiveFrom).reversed())
                .toList();
        if (matches.size() > 1) {
            throw new IncorrectResultSizeDataAccessException(
                    "ambiguous active meeting-zone mapping for " + meetingCode, 1, matches.size());
        }
        return matches.stream()
                .findFirst()
                .map(MeetingZoneMappingEntity::getZoneCode)
                .map(zone -> zone.toUpperCase(Locale.ROOT));
    }

    private boolean isEffective(MeetingZoneMappingEntity mapping, Instant effectiveAt) {
        return !effectiveAt.isBefore(mapping.getEffectiveFrom())
                && (mapping.getEffectiveTo() == null || effectiveAt.isBefore(mapping.getEffectiveTo()));
    }
}
