package com.kilnstead.timer;

import java.util.Locale;

/**
 * Pure Java formatting and validation helpers for the P6 Timer app.
 */
public final class TimerFormatter {

    private TimerFormatter() {
        // Utility class.
    }

    /**
     * Formats milliseconds as MM:SS, or HH:MM:SS when duration is 1 hour or longer.
     * Negative values are clamped to 00:00.
     */
    public static String formatMillis(long millis) {
        long safeMillis = Math.max(0L, millis);
        long totalSeconds = (safeMillis + 999L) / 1000L;
        if (safeMillis == 0L) {
            totalSeconds = 0L;
        }
        long hours = totalSeconds / 3600L;
        long minutes = (totalSeconds % 3600L) / 60L;
        long seconds = totalSeconds % 60L;

        if (hours > 0L) {
            return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }

    /**
     * Parses minutes and seconds text into milliseconds.
     * Returns -1 if either input is non-numeric, negative, seconds is >= 60, or total is 0.
     */
    public static long parseDurationMillis(String minutesText, String secondsText) {
        String minStr = minutesText == null ? "" : minutesText.trim();
        String secStr = secondsText == null ? "" : secondsText.trim();

        int minutes = 0;
        int seconds = 0;
        try {
            if (!minStr.isEmpty()) {
                minutes = Integer.parseInt(minStr);
            }
            if (!secStr.isEmpty()) {
                seconds = Integer.parseInt(secStr);
            }
        } catch (NumberFormatException ex) {
            return -1L;
        }

        if (minutes < 0 || seconds < 0 || seconds >= 60) {
            return -1L;
        }
        long totalSeconds = (minutes * 60L) + seconds;
        if (totalSeconds <= 0L) {
            return -1L;
        }
        return totalSeconds * 1000L;
    }
}

