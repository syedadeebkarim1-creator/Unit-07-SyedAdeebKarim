package com.kilnstead.makersweek.database;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.kilnstead.makersweek.models.PassportEntry;
import com.kilnstead.makersweek.models.PassportExportItem;
import com.kilnstead.makersweek.models.SessionListItem;
import com.kilnstead.makersweek.models.SyncResult;
import com.kilnstead.makersweek.models.VenueSummary;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.PrefsManager;
import com.kilnstead.makersweek.utils.ProgrammeJsonParser;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class RepositoryInstrumentedTest {

    private static final String TEST_DB_NAME = "kilnstead_repo_test.db";
    private static final String TEST_PREFS_NAME = "kilnstead_repo_test_prefs";
    private static final long NOW_UTC = 1_760_000_000_000L;

    private Context context;
    private DatabaseHelper dbHelper;
    private SharedPreferences rawPrefs;
    private PrefsManager prefs;
    private ProgrammeRepository programmeRepo;
    private PassportRepository passportRepo;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DB_NAME);
        dbHelper = new DatabaseHelper(context, TEST_DB_NAME);
        rawPrefs = context.getSharedPreferences(TEST_PREFS_NAME, Context.MODE_PRIVATE);
        rawPrefs.edit().clear().commit();
        prefs = new PrefsManager(rawPrefs);
        programmeRepo = new ProgrammeRepository(dbHelper);
        passportRepo = new PassportRepository(dbHelper);
    }

    @After
    public void tearDown() {
        dbHelper.close();
        context.deleteDatabase(TEST_DB_NAME);
        rawPrefs.edit().clear().commit();
    }

    @Test
    public void seedFromAssetsIfNeeded_populatesOnceAndIsIdempotent() {
        SyncResult first = programmeRepo.seedFromAssetsIfNeeded(context, prefs, NOW_UTC);
        assertEquals(SyncResult.Status.UPDATED, first.getStatus());
        assertEquals(4, programmeRepo.countActiveVenues());
        assertEquals(6, programmeRepo.countActiveSessions());
        assertTrue(prefs.isSeedLoaded());
        assertEquals(Constants.SYNC_SOURCE_BUNDLED_SEED, prefs.getSyncSource());

        SyncResult second = programmeRepo.seedFromAssetsIfNeeded(context, prefs, NOW_UTC + 1000L);
        assertEquals(SyncResult.Status.NOT_MODIFIED, second.getStatus());
        assertEquals(6, programmeRepo.countActiveSessions());
    }

    @Test
    public void programmeFiltersAndVenueSummaries_returnAccurateResults() {
        programmeRepo.seedFromAssetsIfNeeded(context, prefs, NOW_UTC);

        // Distinct days ordered chronologically & categories alphabetically
        List<String> days = programmeRepo.getDistinctDays();
        assertEquals(2, days.size());
        assertEquals("Day 1", days.get(0));
        assertEquals("Day 2", days.get(1));

        List<String> categories = programmeRepo.getDistinctCategories();
        assertTrue(categories.contains("Ceramics"));
        assertTrue(categories.contains("Woodworking"));

        // Include vs exclude cancelled
        List<SessionListItem> all = programmeRepo.getSessionListItems(null, null, null, null, false, true, false);
        List<SessionListItem> activeNoCancel = programmeRepo.getSessionListItems(null, null, null, null, false, false, false);
        assertEquals(6, all.size());
        assertEquals(5, activeNoCancel.size());

        // Search & venue filter
        List<SessionListItem> kilnCeramics = programmeRepo.getSessionListItems(
                "stoneware", "Day 1", "Ceramics", "sample_kiln_barn", false, true, false
        );
        assertEquals(1, kilnCeramics.size());
        assertEquals("sample_sess_001", kilnCeramics.get(0).getSession().getSessionId());

        // Venue summaries show accurate active counts
        List<VenueSummary> summaries = programmeRepo.getVenueSummaries(false);
        assertEquals(4, summaries.size());
        int kilnCount = -1;
        for (VenueSummary summary : summaries) {
            if ("sample_kiln_barn".equals(summary.getVenue().getVenueId())) {
                kilnCount = summary.getActiveSessionCount();
            }
        }
        assertEquals(3, kilnCount);
    }

    @Test
    public void passportRepository_verifiesStudioCodeAndPreservesStateAcrossSync() throws Exception {
        programmeRepo.seedFromAssetsIfNeeded(context, prefs, NOW_UTC);

        // Bookmark and save note first
        passportRepo.setBookmarked("sample_sess_001", true, NOW_UTC + 10L);
        passportRepo.savePersonalNote("sample_sess_001", "Loved the clay demonstration", NOW_UTC + 20L);
        assertEquals(1, passportRepo.getBookmarkedCount());
        assertEquals(0, passportRepo.getStampedCount());

        // Wrong code & unknown session rejected
        assertEquals(
                PassportRepository.StampVerificationResult.SESSION_NOT_FOUND,
                passportRepo.verifyAndStamp("missing_id", "SAMPLE-KILN-01", NOW_UTC + 30L)
        );
        assertEquals(
                PassportRepository.StampVerificationResult.INVALID_CODE,
                passportRepo.verifyAndStamp("sample_sess_001", "WRONG-99", NOW_UTC + 40L)
        );
        assertEquals(0, passportRepo.getStampedCount());

        // Valid normalized code stamps session and keeps bookmark/note intact
        assertEquals(
                PassportRepository.StampVerificationResult.VERIFIED,
                passportRepo.verifyAndStamp("sample_sess_001", "  sample-kiln-01 ", NOW_UTC + 50L)
        );
        assertEquals(
                PassportRepository.StampVerificationResult.ALREADY_STAMPED,
                passportRepo.verifyAndStamp("sample_sess_001", "SAMPLE-KILN-01", NOW_UTC + 60L)
        );
        assertEquals(1, passportRepo.getStampedCount());

        PassportEntry entry = passportRepo.getEntryForSession("sample_sess_001");
        assertNotNull(entry);
        assertTrue(entry.isBookmarked());
        assertTrue(entry.isStamped());
        assertEquals(Constants.STAMP_METHOD_CODE_VERIFIED, entry.getStampMethod());
        assertEquals("Loved the clay demonstration", entry.getPersonalNote());

        // Saved-only query finds the bookmarked session
        List<SessionListItem> saved = programmeRepo.getSessionListItems(null, null, null, null, true, true, false);
        assertEquals(1, saved.size());
        assertEquals("sample_sess_001", saved.get(0).getSession().getSessionId());

        // Simulate remote programme update that drops sample_sess_001
        String updatedJson = "{\"schema_version\":1,\"programme_version\":\"remote-2.0\","
                + "\"venues\":[{\"venue_id\":\"sample_kiln_barn\",\"name\":\"Kiln Barn Updated\",\"zone\":\"North Yard\"}],"
                + "\"sessions\":[{\"session_id\":\"sample_sess_002\",\"venue_id\":\"sample_kiln_barn\","
                + "\"title\":\"Ash Glaze Updated\",\"maker_name\":\"Maker B\",\"category\":\"Ceramics\","
                + "\"day_label\":\"Day 1\",\"start_time_utc\":\"2026-10-12T13:00:00Z\","
                + "\"end_time_utc\":\"2026-10-12T14:00:00Z\"}]}";
        ProgrammeJsonParser.ParsedProgramme updated = ProgrammeJsonParser.parse(updatedJson, NOW_UTC + 100L);
        SyncResult syncResult = programmeRepo.applyProgramme(updated);

        assertEquals(SyncResult.Status.UPDATED, syncResult.getStatus());
        assertEquals(5, syncResult.getSessionsDeactivated());
        assertEquals(1, programmeRepo.countActiveSessions());
        assertEquals(1, programmeRepo.countActiveVenues());

        // Stamped session is soft-deactivated, NOT deleted, and still appears in Passport export
        SessionListItem deactivated = programmeRepo.getSessionDetailItem("sample_sess_001");
        assertNotNull(deactivated);
        assertFalse(deactivated.getSession().isActive());
        assertTrue(deactivated.isStamped());

        List<PassportExportItem> exports = passportRepo.getExportItems(true);
        assertEquals(1, exports.size());
        assertEquals("sample_sess_001", exports.get(0).getEntry().getSessionId());
        assertEquals("Loved the clay demonstration", exports.get(0).getEntry().getPersonalNote());
        assertFalse(exports.get(0).isSessionActive());
        assertNull(programmeRepo.getVenueById("nonexistent"));
    }
}

