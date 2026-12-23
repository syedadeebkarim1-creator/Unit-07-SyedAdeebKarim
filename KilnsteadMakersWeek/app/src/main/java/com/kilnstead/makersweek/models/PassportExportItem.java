package com.kilnstead.makersweek.models;

/**
 * Read projection combining a {@link PassportEntry} with session and venue details
 * so Passport display and export formatters do not depend on SQLite cursors.
 */
public class PassportExportItem {

    private final PassportEntry entry;
    private final String sessionTitle;
    private final String makerName;
    private final String category;
    private final String dayLabel;
    private final long startTimeUtc;
    private final long endTimeUtc;
    private final String sessionStatus;
    private final boolean sessionActive;
    private final String venueName;
    private final String venueZone;

    public PassportExportItem(
            PassportEntry entry,
            String sessionTitle,
            String makerName,
            String category,
            String dayLabel,
            long startTimeUtc,
            long endTimeUtc,
            String sessionStatus,
            boolean sessionActive,
            String venueName,
            String venueZone
    ) {
        this.entry = entry;
        this.sessionTitle = sessionTitle != null ? sessionTitle : "";
        this.makerName = makerName != null ? makerName : "";
        this.category = category != null ? category : "";
        this.dayLabel = dayLabel != null ? dayLabel : "";
        this.startTimeUtc = startTimeUtc;
        this.endTimeUtc = endTimeUtc;
        this.sessionStatus = sessionStatus != null ? sessionStatus : "";
        this.sessionActive = sessionActive;
        this.venueName = venueName != null ? venueName : "";
        this.venueZone = venueZone != null ? venueZone : "";
    }

    public PassportEntry getEntry() {
        return entry;
    }

    public String getSessionTitle() {
        return sessionTitle;
    }

    public String getMakerName() {
        return makerName;
    }

    public String getCategory() {
        return category;
    }

    public String getDayLabel() {
        return dayLabel;
    }

    public long getStartTimeUtc() {
        return startTimeUtc;
    }

    public long getEndTimeUtc() {
        return endTimeUtc;
    }

    public String getSessionStatus() {
        return sessionStatus;
    }

    public boolean isSessionActive() {
        return sessionActive;
    }

    public String getVenueName() {
        return venueName;
    }

    public String getVenueZone() {
        return venueZone;
    }
}

