package com.kilnstead.makersweek.utils;

import org.junit.Test;

import java.util.Locale;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class DateTimeUtilsTest {

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    private static final TimeZone LONDON = TimeZone.getTimeZone("Europe/London");

    @Test
    public void parseIsoUtcToMillis_validUtcTimestamp_roundTrips() {
        Long millis = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T09:30:00Z");
        assertNotNull(millis);
        assertEquals("2026-10-12T09:30:00Z", DateTimeUtils.formatIsoUtc(millis));
    }

    @Test
    public void parseIsoUtcToMillis_supportsMillisecondsAndOffsets() {
        Long withMillis = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T09:30:00.000Z");
        Long withOffset = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T10:30:00+01:00");
        assertNotNull(withMillis);
        assertNotNull(withOffset);
        assertEquals(withMillis, withOffset);
    }

    @Test
    public void parseIsoUtcToMillis_invalidOrBlank_returnsNull() {
        assertNull(DateTimeUtils.parseIsoUtcToMillis(null));
        assertNull(DateTimeUtils.parseIsoUtcToMillis(""));
        assertNull(DateTimeUtils.parseIsoUtcToMillis("   "));
        assertNull(DateTimeUtils.parseIsoUtcToMillis("not-a-date"));
        assertNull(DateTimeUtils.parseIsoUtcToMillis("2026-13-45T99:99:00Z"));
    }

    @Test
    public void formatTimeRange_normalizesToRequestedTimeZone() {
        long start = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T09:00:00Z");
        long end = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T10:30:00Z");
        assertEquals("09:00 – 10:30", DateTimeUtils.formatTimeRange(start, end, UTC, Locale.UK));
        // October 12 is BST (UTC+1) in Europe/London.
        assertEquals("10:00 – 11:30", DateTimeUtils.formatTimeRange(start, end, LONDON, Locale.UK));
    }

    @Test
    public void formatTimeRange_invertedEnd_returnsStartOnly() {
        long start = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T11:00:00Z");
        long end = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T10:00:00Z");
        assertEquals("11:00", DateTimeUtils.formatTimeRange(start, end, UTC, Locale.UK));
    }

    @Test
    public void formatDateAndDateTime_formatsExpectedTextInUtc() {
        long millis = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T09:30:00Z");
        assertEquals("Mon 12 Oct 2026", DateTimeUtils.formatDate(millis, UTC, Locale.UK));
        assertEquals("Mon 12 Oct, 09:30", DateTimeUtils.formatDateTime(millis, UTC, Locale.UK));
    }
}

