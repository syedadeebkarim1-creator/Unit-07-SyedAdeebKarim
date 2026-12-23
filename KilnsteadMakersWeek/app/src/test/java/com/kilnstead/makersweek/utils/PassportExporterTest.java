package com.kilnstead.makersweek.utils;

import com.kilnstead.makersweek.models.PassportEntry;
import com.kilnstead.makersweek.models.PassportExportItem;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PassportExporterTest {

    private static final long EXPORT_TIME_UTC = DateTimeUtils.parseIsoUtcToMillis("2026-10-13T16:00:00Z");
    private static final long START_UTC = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T09:00:00Z");
    private static final long END_UTC = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T10:30:00Z");
    private static final long STAMPED_UTC = DateTimeUtils.parseIsoUtcToMillis("2026-10-12T10:15:00Z");

    @Test
    public void buildSuggestedFileName_usesUtcDateAndTxtExtension() {
        assertEquals("kilnstead_passport_20261013.txt", PassportExporter.buildSuggestedFileName(EXPORT_TIME_UTC));
    }

    @Test
    public void formatPlainText_emptyList_includesHeaderAndEmptyNotice() {
        String text = PassportExporter.formatPlainText(
                Collections.emptyList(),
                "Learner ID: UE-Edu-0001",
                "Alex Maker",
                "alex@example.com",
                0,
                0,
                5,
                EXPORT_TIME_UTC
        );
        assertTrue(text.contains("KILNSTEAD MAKERS WEEK - MAKER PASSPORT"));
        assertTrue(text.contains("Learner ID: UE-Edu-0001"));
        assertTrue(text.contains("Visitor: Alex Maker"));
        assertTrue(text.contains("Email: alex@example.com"));
        assertTrue(text.contains("Stamps Collected: 0 / 5"));
        assertTrue(text.contains("No passport entries recorded yet."));
    }

    @Test
    public void formatPlainText_stampedBookmarkedArchivedAndNote_formattedCleanly() throws Exception {
        PassportEntry stampedEntry = new PassportEntry(
                1L, "s1", true, true, STAMPED_UTC, Constants.STAMP_METHOD_CODE_VERIFIED, "Great throwing demo", STAMPED_UTC
        );
        PassportExportItem item1 = new PassportExportItem(
                stampedEntry, "Throwing Stoneware Mugs", "Maker A", "Ceramics",
                "Day 1", START_UTC, END_UTC, Constants.SESSION_STATUS_SCHEDULED, true, "Kiln Barn", "North Yard"
        );

        PassportEntry archivedEntry = new PassportEntry(
                2L, "s2", false, true, STAMPED_UTC, Constants.STAMP_METHOD_CODE_VERIFIED, "", STAMPED_UTC
        );
        PassportExportItem item2 = new PassportExportItem(
                archivedEntry, "Archived Session", "Maker B", "Woodworking",
                "Day 1", START_UTC, END_UTC, Constants.SESSION_STATUS_CANCELLED, false, "Timber Workshop", "West Sheds"
        );

        String text = PassportExporter.formatPlainText(
                Arrays.asList(item1, item2),
                "Learner ID: UE-Edu-0001",
                "",
                "",
                2,
                1,
                5,
                EXPORT_TIME_UTC
        );

        assertTrue(text.contains("ENTRIES (2)"));
        assertTrue(text.contains("Throwing Stoneware Mugs"));
        assertTrue(text.contains("Passport Stamp: YES (CODE_VERIFIED)"));
        assertTrue(text.contains("Bookmarked: Yes"));
        assertTrue(text.contains("Note: Great throwing demo"));
        assertTrue(text.contains("Session Status: ARCHIVED"));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PassportExporter.writeUtf8(out, text);
        assertEquals(text, new String(out.toByteArray(), StandardCharsets.UTF_8));
    }
}

