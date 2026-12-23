package com.kilnstead.makersweek.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class PrefsManagerTest {

    private static final String TEST_PREFS_NAME = "kilnstead_test_prefs";

    private Context context;
    private SharedPreferences rawPrefs;
    private PrefsManager prefs;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        rawPrefs = context.getSharedPreferences(TEST_PREFS_NAME, Context.MODE_PRIVATE);
        rawPrefs.edit().clear().commit();
        prefs = new PrefsManager(rawPrefs);
    }

    @After
    public void tearDown() {
        rawPrefs.edit().clear().commit();
    }

    @Test
    public void defaults_matchExpectedValues() {
        assertFalse(prefs.isSeedLoaded());
        assertEquals(0, prefs.getSeedVersion());
        assertEquals("", prefs.getProgrammeVersion());
        assertEquals(0L, prefs.getLastSyncUtc());
        assertEquals(Constants.SYNC_SOURCE_NONE, prefs.getSyncSource());
        assertEquals("", prefs.getHttpEtag());
        assertEquals("", prefs.getHttpLastModified());
        assertFalse(prefs.isWifiOnlySync());
        assertEquals("", prefs.getVisitorName());
        assertEquals("", prefs.getVisitorEmail());
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, prefs.getThemeMode());
        assertTrue(prefs.isShowCancelled());
        assertEquals(Constants.DEFAULT_PASSPORT_GOAL, prefs.getPassportGoal());
    }

    @Test
    public void settersAndClearSyncCache_persistCorrectly() {
        prefs.recordProgrammeApplied("sample-1.0", Constants.SYNC_SOURCE_BUNDLED_SEED, 123456L, true);
        prefs.setHttpEtag("etag-abc");
        prefs.setHttpLastModified("Mon, 12 Oct 2026 09:00:00 GMT");
        prefs.setVisitorName("  Alex Maker  ");
        prefs.setVisitorEmail("  alex@example.com ");
        prefs.setWifiOnlySync(true);
        prefs.setThemeMode(AppCompatDelegate.MODE_NIGHT_YES);
        prefs.setShowCancelled(false);
        prefs.setPassportGoal(0); // Clamped to minimum 1

        assertTrue(prefs.isSeedLoaded());
        assertEquals("sample-1.0", prefs.getProgrammeVersion());
        assertEquals(Constants.SYNC_SOURCE_BUNDLED_SEED, prefs.getSyncSource());
        assertEquals(123456L, prefs.getLastSyncUtc());
        assertEquals("etag-abc", prefs.getHttpEtag());
        assertEquals("Mon, 12 Oct 2026 09:00:00 GMT", prefs.getHttpLastModified());
        assertEquals("Alex Maker", prefs.getVisitorName());
        assertEquals("alex@example.com", prefs.getVisitorEmail());
        assertTrue(prefs.isWifiOnlySync());
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, prefs.getThemeMode());
        assertFalse(prefs.isShowCancelled());
        assertEquals(1, prefs.getPassportGoal());

        prefs.clearSyncCache();
        assertEquals("", prefs.getHttpEtag());
        assertEquals("", prefs.getHttpLastModified());
        // Visitor preferences untouched
        assertEquals("Alex Maker", prefs.getVisitorName());
        assertTrue(prefs.isSeedLoaded());
    }
}

