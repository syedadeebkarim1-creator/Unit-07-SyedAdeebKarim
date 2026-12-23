package com.kilnstead.lifecyclelogger;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java helper for formatting timestamped lifecycle entries and maintaining a bounded
 * log buffer so repeated rotations do not grow {@code onSaveInstanceState} indefinitely.
 */
public final class LifecycleLogHelper {

    public static final int MAX_LOG_ENTRIES = 100;
    private static final String TIME_PATTERN = "HH:mm:ss.SSS";

    private LifecycleLogHelper() {
        // Prevent instantiation.
    }

    /**
     * Formats a single lifecycle event entry.
     */
    public static String formatEntry(int sequence, long timestampMs, String callback, String detail) {
        SimpleDateFormat sdf = new SimpleDateFormat(TIME_PATTERN, Locale.US);
        String timeText = sdf.format(new Date(timestampMs));
        if (detail == null || detail.trim().isEmpty()) {
            return "#" + sequence + " [" + timeText + "] " + callback;
        }
        return "#" + sequence + " [" + timeText + "] " + callback + " (" + detail.trim() + ")";
    }

    /**
     * Appends an entry and trims the oldest entries if the list exceeds {@code maxEntries}.
     */
    public static void appendBounded(List<String> entries, String entry, int maxEntries) {
        entries.add(entry);
        int limit = Math.max(1, maxEntries);
        while (entries.size() > limit) {
            entries.remove(0);
        }
    }

    /**
     * Joins log entries into newline-separated display text.
     */
    public static String joinEntries(List<String> entries) {
        if (entries == null || entries.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < entries.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(entries.get(i));
        }
        return sb.toString();
    }
}

