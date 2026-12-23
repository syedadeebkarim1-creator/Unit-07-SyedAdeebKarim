package com.kilnstead.makersweek.models;

/**
 * Read projection pairing a {@link Venue} with its active session count for directory display.
 */
public class VenueSummary {

    private final Venue venue;
    private final int activeSessionCount;

    public VenueSummary(Venue venue, int activeSessionCount) {
        this.venue = venue;
        this.activeSessionCount = activeSessionCount;
    }

    public Venue getVenue() {
        return venue;
    }

    public int getActiveSessionCount() {
        return activeSessionCount;
    }
}

