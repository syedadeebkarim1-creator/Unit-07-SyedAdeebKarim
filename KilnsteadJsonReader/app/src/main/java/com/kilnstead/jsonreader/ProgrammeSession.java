package com.kilnstead.jsonreader;

/**
 * Immutable model representing a single parsed session from {@code programme_update.json}.
 */
public class ProgrammeSession {

    private final String id;
    private final String title;
    private final String maker;
    private final String venue;
    private final String start;
    private final int minutes;
    private final String lang;
    private final int seats;
    private final String stampCode;
    private final String access;

    public ProgrammeSession(
            String id,
            String title,
            String maker,
            String venue,
            String start,
            int minutes,
            String lang,
            int seats,
            String stampCode,
            String access
    ) {
        this.id = id;
        this.title = title;
        this.maker = maker;
        this.venue = venue;
        this.start = start;
        this.minutes = minutes;
        this.lang = lang;
        this.seats = seats;
        this.stampCode = stampCode;
        this.access = access;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMaker() {
        return maker;
    }

    public String getVenue() {
        return venue;
    }

    public String getStart() {
        return start;
    }

    public int getMinutes() {
        return minutes;
    }

    public String getLang() {
        return lang;
    }

    public int getSeats() {
        return seats;
    }

    public String getStampCode() {
        return stampCode;
    }

    public String getAccess() {
        return access;
    }
}

