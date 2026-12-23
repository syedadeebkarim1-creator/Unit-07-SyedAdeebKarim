package com.kilnstead.makersweek.models;

/**
 * Read projection combining a {@link Session}, hosting venue metadata, and the visitor's
 * passport state for efficient single-query display in programme and detail views.
 */
public class SessionListItem {

    private final Session session;
    private final String venueName;
    private final String venueZone;
    private final String venueGuideAssetPath;
    private final boolean bookmarked;
    private final boolean stamped;
    private final Long stampedAtUtc;
    private final String stampMethod;
    private final String personalNote;

    public SessionListItem(
            Session session,
            String venueName,
            String venueZone,
            String venueGuideAssetPath,
            boolean bookmarked,
            boolean stamped,
            Long stampedAtUtc,
            String stampMethod,
            String personalNote
    ) {
        this.session = session;
        this.venueName = venueName != null ? venueName : "";
        this.venueZone = venueZone != null ? venueZone : "";
        this.venueGuideAssetPath = venueGuideAssetPath;
        this.bookmarked = bookmarked;
        this.stamped = stamped;
        this.stampedAtUtc = stampedAtUtc;
        this.stampMethod = stampMethod;
        this.personalNote = personalNote != null ? personalNote : "";
    }

    public Session getSession() {
        return session;
    }

    public String getVenueName() {
        return venueName;
    }

    public String getVenueZone() {
        return venueZone;
    }

    public String getVenueGuideAssetPath() {
        return venueGuideAssetPath;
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
}

