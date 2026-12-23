package com.kilnstead.makersweek.models;

/**
 * Represents a visitor-owned record in the {@code passport_entries} SQLite table.
 * Stored separately from programme data so HTTPS sync updates never erase stamps or notes.
 */
public class PassportEntry {

    private final long entryId;
    private final String sessionId;
    private final boolean bookmarked;
    private final boolean stamped;
    private final Long stampedAtUtc;
    private final String stampMethod;
    private final String personalNote;
    private final long modifiedAtUtc;

    public PassportEntry(
            long entryId,
            String sessionId,
            boolean bookmarked,
            boolean stamped,
            Long stampedAtUtc,
            String stampMethod,
            String personalNote,
            long modifiedAtUtc
    ) {
        this.entryId = entryId;
        this.sessionId = sessionId;
        this.bookmarked = bookmarked;
        this.stamped = stamped;
        this.stampedAtUtc = stampedAtUtc;
        this.stampMethod = stampMethod;
        this.personalNote = personalNote != null ? personalNote : "";
        this.modifiedAtUtc = modifiedAtUtc;
    }

    public long getEntryId() {
        return entryId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public boolean isBookmarked() {
        return bookmarked;
    }

    public boolean isStamped() {
        return stamped;
    }

    public Long getStampedAtUtc() {
        return stampedAtUtc;
    }

    public String getStampMethod() {
        return stampMethod;
    }

    public String getPersonalNote() {
        return personalNote;
    }

    public long getModifiedAtUtc() {
        return modifiedAtUtc;
    }
}

