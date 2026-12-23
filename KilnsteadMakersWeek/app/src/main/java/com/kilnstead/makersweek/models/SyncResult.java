package com.kilnstead.makersweek.models;

/**
 * Structured outcome of an offline seed import or HTTPS programme synchronization attempt.
 */
public class SyncResult {

    public enum Status {
        UPDATED,
        NOT_MODIFIED,
        OFFLINE_SKIPPED,
        FAILED
    }

    private final Status status;
    private final String programmeVersion;
    private final int venuesUpserted;
    private final int sessionsUpserted;
    private final int sessionsDeactivated;
    private final String message;

    public SyncResult(
            Status status,
            String programmeVersion,
            int venuesUpserted,
            int sessionsUpserted,
            int sessionsDeactivated,
            String message
    ) {
        this.status = status;
        this.programmeVersion = programmeVersion != null ? programmeVersion : "";
        this.venuesUpserted = venuesUpserted;
        this.sessionsUpserted = sessionsUpserted;
        this.sessionsDeactivated = sessionsDeactivated;
        this.message = message != null ? message : "";
    }

    public static SyncResult updated(
            String programmeVersion,
            int venuesUpserted,
            int sessionsUpserted,
            int sessionsDeactivated,
            String message
    ) {
        return new SyncResult(
                Status.UPDATED,
                programmeVersion,
                venuesUpserted,
                sessionsUpserted,
                sessionsDeactivated,
                message
        );
    }

    public static SyncResult notModified(String programmeVersion, String message) {
        return new SyncResult(Status.NOT_MODIFIED, programmeVersion, 0, 0, 0, message);
    }

    public static SyncResult offlineSkipped(String message) {
        return new SyncResult(Status.OFFLINE_SKIPPED, "", 0, 0, 0, message);
    }

    public static SyncResult failed(String message) {
        return new SyncResult(Status.FAILED, "", 0, 0, 0, message);
    }

    public Status getStatus() {
        return status;
    }

    public String getProgrammeVersion() {
        return programmeVersion;
    }

    public int getVenuesUpserted() {
        return venuesUpserted;
    }

    public int getSessionsUpserted() {
        return sessionsUpserted;
    }

    public int getSessionsDeactivated() {
        return sessionsDeactivated;
    }

    public String getMessage() {
        return message;
    }

    public boolean isSuccess() {
        return status == Status.UPDATED || status == Status.NOT_MODIFIED;
    }
}

