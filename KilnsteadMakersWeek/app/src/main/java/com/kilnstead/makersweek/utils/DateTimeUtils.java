package com.kilnstead.makersweek.utils;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Date and time formatting/parsing helpers compatible with minSdk 23 without java.time.
 * Creates a fresh SimpleDateFormat instance per call so all methods are thread-safe.
 */
public final class DateTimeUtils {

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private static final String[] ISO_UTC_PATTERNS = {
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mmZ"
    };

    private static final String ISO_OUTPUT_PATTERN = "yyyy-MM-dd'T'HH:mm:ss'Z'";
    private static final String TIME_PATTERN = "HH:mm";
    private static final String DATE_TIME_PATTERN = "EEE d MMM, HH:mm";
    private static final String DATE_PATTERN = "EEE d MMM yyyy";

    private DateTimeUtils() {
        // Prevent instantiation.
    }

    /**
     * Parses an ISO-8601 timestamp string into UTC epoch milliseconds.
     *
     * @param isoString timestamp string (e.g. {@code 2026-10-12T10:30:00Z})
     * @return UTC epoch milliseconds, or {@code null} if null, blank, or unparseable
     */
    public static Long parseIsoUtcToMillis(String isoString) {
        if (isoString == null) {
            return null;
        }
        String trimmed = isoString.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String normalized = normalizeIsoOffsetForApi23(trimmed);
        for (String pattern : ISO_UTC_PATTERNS) {
            SimpleDateFormat parser = createFormatter(pattern, Locale.US, UTC);
            ParsePosition pos = new ParsePosition(0);
            Date parsed = parser.parse(normalized, pos);
            if (parsed != null && pos.getIndex() == normalized.length()) {
                return parsed.getTime();
            }
        }
        return null;
    }

    /**
     * Converts trailing ISO-8601 offsets ({@code Z} or {@code ±HH:mm}) to RFC 822 format
     * ({@code ±HHmm}) so {@link SimpleDateFormat}'s {@code Z} pattern works safely on API 23
     * (where the {@code X} pattern letter is unsupported).
     */
    private static String normalizeIsoOffsetForApi23(String iso) {
        if (iso.endsWith("Z") || iso.endsWith("z")) {
            return iso.substring(0, iso.length() - 1) + "+0000";
        }
        int len = iso.length();
        if (len >= 6 && iso.charAt(len - 3) == ':') {
            char sign = iso.charAt(len - 6);
            if (sign == '+' || sign == '-') {
                return iso.substring(0, len - 3) + iso.substring(len - 2);
            }
        }
        return iso;
    }

    /**
     * Formats UTC epoch milliseconds as an ISO-8601 UTC string ({@code yyyy-MM-dd'T'HH:mm:ss'Z'}).
     */
    public static String formatIsoUtc(long utcMillis) {
        SimpleDateFormat formatter = createFormatter(ISO_OUTPUT_PATTERN, Locale.US, UTC);
        return formatter.format(new Date(utcMillis));
    }

    /**
     * Formats a timestamp as {@code HH:mm} in the device default time zone.
     */
    public static String formatTime(long utcMillis) {
        return formatTime(utcMillis, TimeZone.getDefault(), Locale.getDefault());
    }

    /**
     * Formats a timestamp as {@code HH:mm} using the provided time zone and locale.
     */
    public static String formatTime(long utcMillis, TimeZone timeZone, Locale locale) {
        TimeZone zone = timeZone != null ? timeZone : TimeZone.getDefault();
        Locale loc = locale != null ? locale : Locale.getDefault();
        return createFormatter(TIME_PATTERN, loc, zone).format(new Date(utcMillis));
    }

    /**
     * Formats a start/end range as {@code HH:mm – HH:mm} in the device default time zone.
     */
    public static String formatTimeRange(long startUtcMillis, long endUtcMillis) {
        return formatTimeRange(startUtcMillis, endUtcMillis, TimeZone.getDefault(), Locale.getDefault());
    }

    /**
     * Formats a start/end range as {@code HH:mm – HH:mm}. If {@code endUtcMillis < startUtcMillis},
     * only the formatted start time is returned to avoid displaying an invalid inverted range.
     */
    public static String formatTimeRange(long startUtcMillis, long endUtcMillis, TimeZone timeZone, Locale locale) {
        String start = formatTime(startUtcMillis, timeZone, locale);
        if (endUtcMillis < startUtcMillis) {
            return start;
        }
        String end = formatTime(endUtcMillis, timeZone, locale);
        return start + " – " + end;
    }

    /**
     * Formats a timestamp as {@code EEE d MMM, HH:mm} in the device default time zone.
     */
    public static String formatDateTime(long utcMillis) {
        return formatDateTime(utcMillis, TimeZone.getDefault(), Locale.getDefault());
    }

    /**
     * Formats a timestamp as {@code EEE d MMM, HH:mm} using the provided time zone and locale.
     */
    public static String formatDateTime(long utcMillis, TimeZone timeZone, Locale locale) {
        TimeZone zone = timeZone != null ? timeZone : TimeZone.getDefault();
        Locale loc = locale != null ? locale : Locale.getDefault();
        return createFormatter(DATE_TIME_PATTERN, loc, zone).format(new Date(utcMillis));
    }

    /**
     * Formats a timestamp as {@code EEE d MMM yyyy} in the device default time zone.
     */
    public static String formatDate(long utcMillis) {
        return formatDate(utcMillis, TimeZone.getDefault(), Locale.getDefault());
    }

    /**
     * Formats a timestamp as {@code EEE d MMM yyyy} using the provided time zone and locale.
     */
    public static String formatDate(long utcMillis, TimeZone timeZone, Locale locale) {
        TimeZone zone = timeZone != null ? timeZone : TimeZone.getDefault();
        Locale loc = locale != null ? locale : Locale.getDefault();
        return createFormatter(DATE_PATTERN, loc, zone).format(new Date(utcMillis));
    }

    private static SimpleDateFormat createFormatter(String pattern, Locale locale, TimeZone timeZone) {
        SimpleDateFormat sdf = new SimpleDateFormat(pattern, locale);
        sdf.setLenient(false);
        sdf.setTimeZone(timeZone);
        return sdf;
    }
}
