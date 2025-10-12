package com.zero.dividend.dataaccess;

import com.zero.common.domain.events.race.RaceRunnerResult;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "dividend_race_result")
class RaceResultEntity {

    @Id
    private String raceId;

    @Convert(converter = RaceRunnerResultListConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<RaceRunnerResult> placings;

    @Convert(converter = StringListConverter.class)
    @Column(columnDefinition = "TEXT")
    private List<String> scratchedRunners;

    private Instant publishedAt;

    private String ruleVersion;

    protected RaceResultEntity() {
    }

    RaceResultEntity(String raceId,
                     List<RaceRunnerResult> placings,
                     List<String> scratchedRunners,
                     Instant publishedAt,
                     String ruleVersion) {
        this.raceId = raceId;
        this.placings = placings;
        this.scratchedRunners = scratchedRunners;
        this.publishedAt = publishedAt;
        this.ruleVersion = ruleVersion;
    }

    String getRaceId() {
        return raceId;
    }

    List<RaceRunnerResult> getPlacings() {
        return placings;
    }

    List<String> getScratchedRunners() {
        return scratchedRunners;
    }

    Instant getPublishedAt() {
        return publishedAt;
    }

    String getRuleVersion() {
        return ruleVersion;
    }
}
