package com.zero.common.domain.racing;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Fixture definition for a racing club meeting.
 */
public final class ClubMeeting {

    private final String meetingId;
    private final LocalDate fixtureDate;
    private final String venue;
    private final List<ClubMeetingRace> races;

    public ClubMeeting(String meetingId, LocalDate fixtureDate, String venue, List<ClubMeetingRace> races) {
        this.meetingId = Objects.requireNonNull(meetingId, "meetingId");
        this.fixtureDate = Objects.requireNonNull(fixtureDate, "fixtureDate");
        this.venue = Objects.requireNonNull(venue, "venue");
        this.races = List.copyOf(Objects.requireNonNull(races, "races"));
    }

    public String meetingId() {
        return meetingId;
    }

    public LocalDate fixtureDate() {
        return fixtureDate;
    }

    public String venue() {
        return venue;
    }

    public List<ClubMeetingRace> races() {
        return races;
    }
}
