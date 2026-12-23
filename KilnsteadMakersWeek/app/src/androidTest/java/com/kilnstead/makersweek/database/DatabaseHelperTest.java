package com.kilnstead.makersweek.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.kilnstead.makersweek.utils.Constants;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class DatabaseHelperTest {

    private static final String TEST_DB_NAME = "kilnstead_test.db";

    private Context context;
    private DatabaseHelper dbHelper;
    private SQLiteDatabase db;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DB_NAME);
        dbHelper = new DatabaseHelper(context, TEST_DB_NAME);
        db = dbHelper.getWritableDatabase();
    }

    @After
    public void tearDown() {
        if (db != null && db.isOpen()) {
            db.close();
        }
        if (dbHelper != null) {
            dbHelper.close();
        }
        context.deleteDatabase(TEST_DB_NAME);
    }

    @Test
    public void schema_createsExactlyThreeAppTablesAndIndexesWithForeignKeysEnabled() {
        Set<String> tables = queryNames(
                "SELECT name FROM sqlite_master WHERE type='table' "
                        + "AND name NOT IN ('android_metadata', 'sqlite_sequence');"
        );
        assertEquals(3, tables.size());
        assertTrue(tables.contains(DbContract.VenuesTable.TABLE_NAME));
        assertTrue(tables.contains(DbContract.SessionsTable.TABLE_NAME));
        assertTrue(tables.contains(DbContract.PassportEntriesTable.TABLE_NAME));

        Set<String> indexes = queryNames(
                "SELECT name FROM sqlite_master WHERE type='index' AND name LIKE 'idx_%';"
        );
        assertEquals(3, indexes.size());
        assertTrue(indexes.contains("idx_sessions_venue_id"));
        assertTrue(indexes.contains("idx_sessions_day_start"));
        assertTrue(indexes.contains("idx_passport_flags"));

        try (Cursor cursor = db.rawQuery("PRAGMA foreign_keys;", null)) {
            assertTrue(cursor.moveToFirst());
            assertEquals(1, cursor.getInt(0));
        }
    }

    @Test
    public void crud_venuesSessionsAndPassportEntries_workCorrectly() {
        // Create
        assertTrue(db.insertOrThrow(DbContract.VenuesTable.TABLE_NAME, null, sampleVenue("v1", "Kiln Barn")) > 0);
        assertTrue(db.insertOrThrow(DbContract.SessionsTable.TABLE_NAME, null, sampleSession("s1", "v1", "Throwing Mugs")) > 0);
        long entryId = db.insertOrThrow(DbContract.PassportEntriesTable.TABLE_NAME, null, samplePassportEntry("s1", 1, 0, "Great demo"));
        assertTrue(entryId > 0);

        // Read
        try (Cursor c = db.query(
                DbContract.VenuesTable.TABLE_NAME,
                new String[]{DbContract.VenuesTable.COL_NAME},
                DbContract.VenuesTable.COL_VENUE_ID + "=?",
                new String[]{"v1"},
                null, null, null
        )) {
            assertTrue(c.moveToFirst());
            assertEquals("Kiln Barn", c.getString(0));
        }

        // Update venue, session, passport entry
        ContentValues venueUpdate = new ContentValues();
        venueUpdate.put(DbContract.VenuesTable.COL_NAME, "Kiln Barn Updated");
        assertEquals(1, db.update(
                DbContract.VenuesTable.TABLE_NAME,
                venueUpdate,
                DbContract.VenuesTable.COL_VENUE_ID + "=?",
                new String[]{"v1"}
        ));

        ContentValues sessionUpdate = new ContentValues();
        sessionUpdate.put(DbContract.SessionsTable.COL_STATUS, Constants.SESSION_STATUS_RESCHEDULED);
        assertEquals(1, db.update(
                DbContract.SessionsTable.TABLE_NAME,
                sessionUpdate,
                DbContract.SessionsTable.COL_SESSION_ID + "=?",
                new String[]{"s1"}
        ));

        ContentValues passportUpdate = new ContentValues();
        passportUpdate.put(DbContract.PassportEntriesTable.COL_IS_STAMPED, 1);
        passportUpdate.put(DbContract.PassportEntriesTable.COL_STAMP_METHOD, Constants.STAMP_METHOD_CODE_VERIFIED);
        passportUpdate.put(DbContract.PassportEntriesTable.COL_STAMPED_AT_UTC, 1_760_000_500_000L);
        assertEquals(1, db.update(
                DbContract.PassportEntriesTable.TABLE_NAME,
                passportUpdate,
                DbContract.PassportEntriesTable.COL_SESSION_ID + "=?",
                new String[]{"s1"}
        ));

        try (Cursor c = db.query(
                DbContract.PassportEntriesTable.TABLE_NAME,
                new String[]{
                        DbContract.PassportEntriesTable.COL_IS_STAMPED,
                        DbContract.PassportEntriesTable.COL_STAMP_METHOD,
                        DbContract.PassportEntriesTable.COL_PERSONAL_NOTE
                },
                DbContract.PassportEntriesTable.COL_SESSION_ID + "=?",
                new String[]{"s1"},
                null, null, null
        )) {
            assertTrue(c.moveToFirst());
            assertEquals(1, c.getInt(0));
            assertEquals(Constants.STAMP_METHOD_CODE_VERIFIED, c.getString(1));
            assertEquals("Great demo", c.getString(2));
        }

        // Delete in child-to-parent order succeeds
        assertEquals(1, db.delete(
                DbContract.PassportEntriesTable.TABLE_NAME,
                DbContract.PassportEntriesTable.COL_SESSION_ID + "=?",
                new String[]{"s1"}
        ));
        assertEquals(1, db.delete(
                DbContract.SessionsTable.TABLE_NAME,
                DbContract.SessionsTable.COL_SESSION_ID + "=?",
                new String[]{"s1"}
        ));
        assertEquals(1, db.delete(
                DbContract.VenuesTable.TABLE_NAME,
                DbContract.VenuesTable.COL_VENUE_ID + "=?",
                new String[]{"v1"}
        ));
    }

    @Test
    public void foreignKeys_rejectOrphanSessionAndOrphanPassportEntry() {
        try {
            db.insertOrThrow(DbContract.SessionsTable.TABLE_NAME, null, sampleSession("s_orphan", "missing_venue", "Orphan"));
            fail("Expected SQLiteConstraintException for missing venue_id");
        } catch (SQLiteConstraintException expected) {
            // Expected.
        }

        try {
            db.insertOrThrow(DbContract.PassportEntriesTable.TABLE_NAME, null, samplePassportEntry("missing_session", 1, 0, ""));
            fail("Expected SQLiteConstraintException for missing session_id");
        } catch (SQLiteConstraintException expected) {
            // Expected.
        }
    }

    @Test
    public void constraints_enforceUniquePassportPerSession() {
        db.insertOrThrow(DbContract.VenuesTable.TABLE_NAME, null, sampleVenue("v1", "Kiln Barn"));
        db.insertOrThrow(DbContract.SessionsTable.TABLE_NAME, null, sampleSession("s1", "v1", "Throwing Mugs"));
        db.insertOrThrow(DbContract.PassportEntriesTable.TABLE_NAME, null, samplePassportEntry("s1", 1, 0, "First"));

        try {
            db.insertOrThrow(DbContract.PassportEntriesTable.TABLE_NAME, null, samplePassportEntry("s1", 0, 1, "Duplicate"));
            fail("Expected SQLiteConstraintException for duplicate session_id in passport_entries");
        } catch (SQLiteConstraintException expected) {
            // Expected.
        }
    }

    @Test
    public void foreignKeys_restrictDeleteOfReferencedVenueAndSession() {
        db.insertOrThrow(DbContract.VenuesTable.TABLE_NAME, null, sampleVenue("v1", "Kiln Barn"));
        db.insertOrThrow(DbContract.SessionsTable.TABLE_NAME, null, sampleSession("s1", "v1", "Throwing Mugs"));
        db.insertOrThrow(DbContract.PassportEntriesTable.TABLE_NAME, null, samplePassportEntry("s1", 0, 1, "Stamped"));

        try {
            db.delete(
                    DbContract.VenuesTable.TABLE_NAME,
                    DbContract.VenuesTable.COL_VENUE_ID + "=?",
                    new String[]{"v1"}
            );
            fail("Expected SQLiteConstraintException when deleting referenced venue");
        } catch (SQLiteConstraintException expected) {
            // Expected.
        }

        try {
            db.delete(
                    DbContract.SessionsTable.TABLE_NAME,
                    DbContract.SessionsTable.COL_SESSION_ID + "=?",
                    new String[]{"s1"}
            );
            fail("Expected SQLiteConstraintException when deleting referenced session");
        } catch (SQLiteConstraintException expected) {
            // Expected.
        }
    }

    @Test
    public void softDeactivation_preservesVisitorPassportEntry() {
        db.insertOrThrow(DbContract.VenuesTable.TABLE_NAME, null, sampleVenue("v1", "Kiln Barn"));
        db.insertOrThrow(DbContract.SessionsTable.TABLE_NAME, null, sampleSession("s1", "v1", "Throwing Mugs"));
        db.insertOrThrow(DbContract.PassportEntriesTable.TABLE_NAME, null, samplePassportEntry("s1", 1, 1, "Keep me"));

        ContentValues deactivate = new ContentValues();
        deactivate.put(DbContract.SessionsTable.COL_IS_ACTIVE, 0);
        assertEquals(1, db.update(
                DbContract.SessionsTable.TABLE_NAME,
                deactivate,
                DbContract.SessionsTable.COL_SESSION_ID + "=?",
                new String[]{"s1"}
        ));

        try (Cursor c = db.query(
                DbContract.PassportEntriesTable.TABLE_NAME,
                new String[]{DbContract.PassportEntriesTable.COL_IS_STAMPED, DbContract.PassportEntriesTable.COL_PERSONAL_NOTE},
                DbContract.PassportEntriesTable.COL_SESSION_ID + "=?",
                new String[]{"s1"},
                null, null, null
        )) {
            assertTrue(c.moveToFirst());
            assertEquals(1, c.getInt(0));
            assertEquals("Keep me", c.getString(1));
        }
    }

    @Test
    public void foreignKeys_onUpdateCascadePropagatesPrimaryKeyChanges() {
        db.insertOrThrow(DbContract.VenuesTable.TABLE_NAME, null, sampleVenue("v_old", "Kiln Barn"));
        db.insertOrThrow(DbContract.SessionsTable.TABLE_NAME, null, sampleSession("s_old", "v_old", "Throwing Mugs"));
        db.insertOrThrow(DbContract.PassportEntriesTable.TABLE_NAME, null, samplePassportEntry("s_old", 1, 1, "Cascaded"));

        ContentValues venueRename = new ContentValues();
        venueRename.put(DbContract.VenuesTable.COL_VENUE_ID, "v_new");
        assertEquals(1, db.update(
                DbContract.VenuesTable.TABLE_NAME,
                venueRename,
                DbContract.VenuesTable.COL_VENUE_ID + "=?",
                new String[]{"v_old"}
        ));

        ContentValues sessionRename = new ContentValues();
        sessionRename.put(DbContract.SessionsTable.COL_SESSION_ID, "s_new");
        assertEquals(1, db.update(
                DbContract.SessionsTable.TABLE_NAME,
                sessionRename,
                DbContract.SessionsTable.COL_SESSION_ID + "=?",
                new String[]{"s_old"}
        ));

        try (Cursor c = db.query(
                DbContract.SessionsTable.TABLE_NAME,
                new String[]{DbContract.SessionsTable.COL_VENUE_ID},
                DbContract.SessionsTable.COL_SESSION_ID + "=?",
                new String[]{"s_new"},
                null, null, null
        )) {
            assertTrue(c.moveToFirst());
            assertEquals("v_new", c.getString(0));
        }

        try (Cursor c = db.query(
                DbContract.PassportEntriesTable.TABLE_NAME,
                new String[]{DbContract.PassportEntriesTable.COL_PERSONAL_NOTE},
                DbContract.PassportEntriesTable.COL_SESSION_ID + "=?",
                new String[]{"s_new"},
                null, null, null
        )) {
            assertTrue(c.moveToFirst());
            assertEquals("Cascaded", c.getString(0));
        }
    }

    @Test
    public void onDowngrade_throwsWithoutDroppingPassportEntries() {
        db.insertOrThrow(DbContract.VenuesTable.TABLE_NAME, null, sampleVenue("v1", "Kiln Barn"));
        db.insertOrThrow(DbContract.SessionsTable.TABLE_NAME, null, sampleSession("s1", "v1", "Throwing Mugs"));
        db.insertOrThrow(DbContract.PassportEntriesTable.TABLE_NAME, null, samplePassportEntry("s1", 1, 1, "Protected"));

        try {
            dbHelper.onDowngrade(db, 2, 1);
            fail("Expected SQLiteException on database downgrade");
        } catch (SQLiteException expected) {
            // Expected fail-safe behavior.
        }

        try (Cursor c = db.query(
                DbContract.PassportEntriesTable.TABLE_NAME,
                new String[]{DbContract.PassportEntriesTable.COL_PERSONAL_NOTE},
                DbContract.PassportEntriesTable.COL_SESSION_ID + "=?",
                new String[]{"s1"},
                null, null, null
        )) {
            assertTrue(c.moveToFirst());
            assertEquals("Protected", c.getString(0));
        }
    }

    private Set<String> queryNames(String sql) {
        Set<String> names = new HashSet<>();
        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                names.add(cursor.getString(0));
            }
        }
        return names;
    }

    private ContentValues sampleVenue(String id, String name) {
        ContentValues values = new ContentValues();
        values.put(DbContract.VenuesTable.COL_VENUE_ID, id);
        values.put(DbContract.VenuesTable.COL_NAME, name);
        values.put(DbContract.VenuesTable.COL_ZONE, "North Yard");
        values.put(DbContract.VenuesTable.COL_IS_ACCESSIBLE, 1);
        values.put(DbContract.VenuesTable.COL_IS_ACTIVE, 1);
        return values;
    }

    private ContentValues sampleSession(String sessionId, String venueId, String title) {
        ContentValues values = new ContentValues();
        values.put(DbContract.SessionsTable.COL_SESSION_ID, sessionId);
        values.put(DbContract.SessionsTable.COL_VENUE_ID, venueId);
        values.put(DbContract.SessionsTable.COL_TITLE, title);
        values.put(DbContract.SessionsTable.COL_MAKER_NAME, "Sample Maker");
        values.put(DbContract.SessionsTable.COL_CATEGORY, "Ceramics");
        values.put(DbContract.SessionsTable.COL_DAY_LABEL, "Day 1");
        values.put(DbContract.SessionsTable.COL_START_TIME_UTC, 1_760_000_000_000L);
        values.put(DbContract.SessionsTable.COL_END_TIME_UTC, 1_760_003_600_000L);
        values.put(DbContract.SessionsTable.COL_STATUS, Constants.SESSION_STATUS_SCHEDULED);
        values.put(DbContract.SessionsTable.COL_IS_ACTIVE, 1);
        values.put(DbContract.SessionsTable.COL_UPDATED_AT_UTC, 1_760_000_000_000L);
        return values;
    }

    private ContentValues samplePassportEntry(String sessionId, int bookmarked, int stamped, String note) {
        ContentValues values = new ContentValues();
        values.put(DbContract.PassportEntriesTable.COL_SESSION_ID, sessionId);
        values.put(DbContract.PassportEntriesTable.COL_IS_BOOKMARKED, bookmarked);
        values.put(DbContract.PassportEntriesTable.COL_IS_STAMPED, stamped);
        if (stamped == 1) {
            values.put(DbContract.PassportEntriesTable.COL_STAMPED_AT_UTC, 1_760_000_100_000L);
            values.put(DbContract.PassportEntriesTable.COL_STAMP_METHOD, Constants.STAMP_METHOD_CODE_VERIFIED);
        }
        values.put(DbContract.PassportEntriesTable.COL_PERSONAL_NOTE, note);
        values.put(DbContract.PassportEntriesTable.COL_MODIFIED_AT_UTC, 1_760_000_100_000L);
        return values;
    }
}

