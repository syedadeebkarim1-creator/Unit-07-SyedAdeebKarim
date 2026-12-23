package com.kilnstead.jsonreader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable container holding parsed programme metadata and its list of sessions.
 */
public class ProgrammeUpdate {

    private final String festival;
    private final String version;
    private final String updated;
    private final List<ProgrammeSession> sessions;

    public ProgrammeUpdate(
            String festival,
            String version,
            String updated,
            List<ProgrammeSession> sessions
    ) {
        this.festival = festival;
        this.version = version;
        this.updated = updated;
        this.sessions = Collections.unmodifiableList(new ArrayList<>(sessions));
    }

    public String getFestival() {
        return festival;
    }

    public String getVersion() {
        return version;
    }

    public String getUpdated() {
        return updated;
    }

    public List<ProgrammeSession> getSessions() {
        return sessions;
    }
}

