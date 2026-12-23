package com.kilnstead.makersweek.models;

import com.kilnstead.makersweek.utils.Constants;

/**
 * Represents a programme session row in the {@code sessions} SQLite table.
 */
public class Session {

    private final String sessionId;
    private final String venueId;
    private final String title;
    private final String makerName;
    private final String category;
    private final String dayLabel;
    private final long startTimeUtc;
    private final long endTimeUtc;
    private final String summary;
    private final String materialsNote;
    private final String stampCodeHash;
    private final String stampCodeSalt;
    private final String status;
    private final boolean active;
    private final long updatedAtUtc;

    public Session(
            String sessionId,
            String venueId,
            String title,
            String makerName,
            String category,
            String dayLabel,
            long startTimeUtc,
            long endTimeUtc,
            String summary,
            String materialsNote,
            String stampCodeHash,
            String stampCodeSalt,
            String status,
            boolean active,
            long updatedAtUtc
    ) {
        this.sessionId = sessionId;
        this.venueId = venueId;
        this.title = title;
        this.makerName = makerName;
        this.category = category;
        this.dayLabel = dayLabel;
        this.startTimeUtc = startTimeUtc;
        this.endTimeUtc = endTimeUtc;
        this.summary = summary != null ? summary : "";
        this.materialsNote = materialsNote != null ? materialsNote : "";
        this.stampCodeHash = stampCodeHash;
        this.stampCodeSalt = stampCodeSalt;
        this.status = status != null ? status : Constants.SESSION_STATUS_SCHEDULED;
        this.active = active;
        this.updatedAtUtc = updatedAtUtc;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getVenueId() {
        return venueId;
    }

    public String getTitle() {
        return title;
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

    public String getSummary() {
        return summary;
    }

    public String getMaterialsNote() {
        return materialsNote;
    }

    public String getStampCodeHash() {
        return stampCodeHash;
    }

    public String getStampCodeSalt() {
        return stampCodeSalt;
    }

    public String getStatus() {
        return status;
    }

    public boolean isActive() {
        return active;
    }

    public long getUpdatedAtUtc() {
        return updatedAtUtc;
    }

    public boolean isCancelled() {
        return Constants.SESSION_STATUS_CANCELLED.equals(status);
    }

    public boolean hasStampCode() {
        return stampCodeHash != null && !stampCodeHash.trim().isEmpty();
    }
}

