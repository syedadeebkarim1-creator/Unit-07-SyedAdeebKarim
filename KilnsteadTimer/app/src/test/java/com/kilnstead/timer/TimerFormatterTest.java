package com.kilnstead.timer;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimerFormatterTest {

    @Test
    public void formatMillis_formatsZeroAndSeconds() {
        assertEquals("00:00", TimerFormatter.formatMillis(0L));
        assertEquals("00:00", TimerFormatter.formatMillis(-5000L));
        assertEquals("00:01", TimerFormatter.formatMillis(1000L));
        assertEquals("00:05", TimerFormatter.formatMillis(4200L));
        assertEquals("00:59", TimerFormatter.formatMillis(59_000L));
    }

    @Test
    public void formatMillis_formatsMinutesAndHours() {
        assertEquals("01:00", TimerFormatter.formatMillis(60_000L));
        assertEquals("05:00", TimerFormatter.formatMillis(5L * 60_000L));
        assertEquals("01:00:00", TimerFormatter.formatMillis(3600_000L));
        assertEquals("01:05:30", TimerFormatter.formatMillis((3600L + 300L + 30L) * 1000L));
    }

    @Test
    public void parseDurationMillis_acceptsValidInputs() {
        assertEquals(300_000L, TimerFormatter.parseDurationMillis("5", "0"));
        assertEquals(90_000L, TimerFormatter.parseDurationMillis("1", "30"));
        assertEquals(45_000L, TimerFormatter.parseDurationMillis("", "45"));
        assertEquals(120_000L, TimerFormatter.parseDurationMillis("2", ""));
    }

    @Test
    public void parseDurationMillis_rejectsInvalidInputs() {
        assertEquals(-1L, TimerFormatter.parseDurationMillis("", ""));
        assertEquals(-1L, TimerFormatter.parseDurationMillis("0", "0"));
        assertEquals(-1L, TimerFormatter.parseDurationMillis("1", "60"));
        assertEquals(-1L, TimerFormatter.parseDurationMillis("-1", "10"));
        assertEquals(-1L, TimerFormatter.parseDurationMillis("abc", "10"));
    }
}

