package com.kilnstead.makersweek.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.kilnstead.makersweek.database.DbContract.PassportEntriesTable;
import com.kilnstead.makersweek.database.DbContract.SessionsTable;
import com.kilnstead.makersweek.database.DbContract.VenuesTable;
import com.kilnstead.makersweek.models.PassportEntry;
import com.kilnstead.makersweek.models.PassportExportItem;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.StampCodeVerifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository encapsulating visitor-owned {@code passport_entries} operations:
 * bookmarks, studio-code-verified stamps, personal notes, and export queries.
 */
public class PassportRepository {

    public enum StampVerificationResult {
        VERIFIED,
        ALREADY_STAMPED,
        INVALID_CODE,
        CODE_NOT_CONFIGURED,
        SESSION_NOT_FOUND
    }

    private final DatabaseHelper dbHelper;

    public PassportRepository(Context context) {
        this(DatabaseHelper.getInstance(context));
    }

    public PassportRepository(DatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /**
     * Returns the visitor's passport entry for the given session, or {@code null} if none exists.
     */
    public PassportEntry getEntryForSession(String sessionId) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            return null;
        }
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT "
                + PassportEntriesTable.COL_ENTRY_ID + ", "
                + PassportEntriesTable.COL_SESSION_ID + ", "
                + PassportEntriesTable.COL_IS_BOOKMARKED + ", "
                + PassportEntriesTable.COL_IS_STAMPED + ", "
                + PassportEntriesTable.COL_STAMPED_AT_UTC + ", "
                + PassportEntriesTable.COL_STAMP_METHOD + ", "
                + PassportEntriesTable.COL_PERSONAL_NOTE + ", "
                + PassportEntriesTable.COL_MODIFIED_AT_UTC
                + " FROM " + PassportEntriesTable.TABLE_NAME
                + " WHERE " + PassportEntriesTable.COL_SESSION_ID + " = ? LIMIT 1";
        try (Cursor c = db.rawQuery(sql, new String[]{sessionId})) {
            return c.moveToFirst() ? readEntry(c, 0) : null;
        }
    }

    /**
     * Updates the bookmark flag for a session while preserving any existing stamp or personal note.
     */
    public void setBookmarked(String sessionId, boolean bookmarked, long nowUtc) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            if (!ensureRowExists(db, sessionId, nowUtc)) {
                return;
            }
            ContentValues values = new ContentValues();
            values.put(PassportEntriesTable.COL_IS_BOOKMARKED, bookmarked ? 1 : 0);
            values.put(PassportEntriesTable.COL_MODIFIED_AT_UTC, nowUtc);
            db.update(
                    PassportEntriesTable.TABLE_NAME,
                    values,
                    PassportEntriesTable.COL_SESSION_ID + " = ?",
                    new String[]{sessionId}
            );
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Saves a personal reflection/note for a session while preserving bookmark and stamp state.
     */
    public void savePersonalNote(String sessionId, String note, long nowUtc) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String safeNote = note != null ? note.trim() : "";
        db.beginTransaction();
        try {
            if (!ensureRowExists(db, sessionId, nowUtc)) {
                return;
            }
            ContentValues values = new ContentValues();
            values.put(PassportEntriesTable.COL_PERSONAL_NOTE, safeNote);
            values.put(PassportEntriesTable.COL_MODIFIED_AT_UTC, nowUtc);
            db.update(
                    PassportEntriesTable.TABLE_NAME,
                    values,
                    PassportEntriesTable.COL_SESSION_ID + " = ?",
                    new String[]{sessionId}
            );
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Verifies a maker/studio code against the session's stored salted SHA-256 hash and,
     * only on match, records a {@code CODE_VERIFIED} stamp in {@code passport_entries}.
     *
     * <p>Does not permit unverified manual stamping.</p>
     */
    public StampVerificationResult verifyAndStamp(String sessionId, String enteredCode, long nowUtc) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            return StampVerificationResult.SESSION_NOT_FOUND;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            final String expectedHash;
            final String salt;
            String sessionSql = "SELECT "
                    + SessionsTable.COL_STAMP_CODE_HASH + ", "
                    + SessionsTable.COL_STAMP_CODE_SALT
                    + " FROM " + SessionsTable.TABLE_NAME
                    + " WHERE " + SessionsTable.COL_SESSION_ID + " = ? LIMIT 1";
            try (Cursor c = db.rawQuery(sessionSql, new String[]{sessionId})) {
                if (!c.moveToFirst()) {
                    return StampVerificationResult.SESSION_NOT_FOUND;
                }
                expectedHash = c.isNull(0) ? null : c.getString(0);
                salt = c.isNull(1) ? null : c.getString(1);
            }

            if (expectedHash == null || expectedHash.trim().isEmpty()) {
                return StampVerificationResult.CODE_NOT_CONFIGURED;
            }

            // Check if already stamped before checking code again.
            String stampedSql = "SELECT " + PassportEntriesTable.COL_IS_STAMPED
                    + " FROM " + PassportEntriesTable.TABLE_NAME
                    + " WHERE " + PassportEntriesTable.COL_SESSION_ID + " = ? LIMIT 1";
            try (Cursor c = db.rawQuery(stampedSql, new String[]{sessionId})) {
                if (c.moveToFirst() && c.getInt(0) == 1) {
                    return StampVerificationResult.ALREADY_STAMPED;
                }
            }

            if (!StampCodeVerifier.verify(enteredCode, expectedHash, salt)) {
                return StampVerificationResult.INVALID_CODE;
            }

            ensureRowExists(db, sessionId, nowUtc);
            ContentValues stampValues = new ContentValues();
            stampValues.put(PassportEntriesTable.COL_IS_STAMPED, 1);
            stampValues.put(PassportEntriesTable.COL_STAMPED_AT_UTC, nowUtc);
            stampValues.put(PassportEntriesTable.COL_STAMP_METHOD, Constants.STAMP_METHOD_CODE_VERIFIED);
            stampValues.put(PassportEntriesTable.COL_MODIFIED_AT_UTC, nowUtc);
            db.update(
                    PassportEntriesTable.TABLE_NAME,
                    stampValues,
                    PassportEntriesTable.COL_SESSION_ID + " = ?",
                    new String[]{sessionId}
            );
            db.setTransactionSuccessful();
            return StampVerificationResult.VERIFIED;
        } finally {
            db.endTransaction();
        }
    }

    public int getStampedCount() {
        return queryCount(
                "SELECT COUNT(*) FROM " + PassportEntriesTable.TABLE_NAME
                        + " WHERE " + PassportEntriesTable.COL_IS_STAMPED + " = 1"
        );
    }

    public int getBookmarkedCount() {
        return queryCount(
                "SELECT COUNT(*) FROM " + PassportEntriesTable.TABLE_NAME
                        + " WHERE " + PassportEntriesTable.COL_IS_BOOKMARKED + " = 1"
        );
    }

    /**
     * Queries passport entries joined with session and venue details for display and export.
     * Intentionally includes sessions later marked inactive or cancelled so earned stamps are
     * never lost from the visitor's Passport.
     */
    public List<PassportExportItem> getExportItems(boolean stampedOnly) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder sql = new StringBuilder()
                .append("SELECT ")
                .append("p.").append(PassportEntriesTable.COL_ENTRY_ID).append(", ")
                .append("p.").append(PassportEntriesTable.COL_SESSION_ID).append(", ")
                .append("p.").append(PassportEntriesTable.COL_IS_BOOKMARKED).append(", ")
                .append("p.").append(PassportEntriesTable.COL_IS_STAMPED).append(", ")
                .append("p.").append(PassportEntriesTable.COL_STAMPED_AT_UTC).append(", ")
                .append("p.").append(PassportEntriesTable.COL_STAMP_METHOD).append(", ")
                .append("p.").append(PassportEntriesTable.COL_PERSONAL_NOTE).append(", ")
                .append("p.").append(PassportEntriesTable.COL_MODIFIED_AT_UTC).append(", ")
                .append("s.").append(SessionsTable.COL_TITLE).append(", ")
                .append("s.").append(SessionsTable.COL_MAKER_NAME).append(", ")
                .append("s.").append(SessionsTable.COL_CATEGORY).append(", ")
                .append("s.").append(SessionsTable.COL_DAY_LABEL).append(", ")
                .append("s.").append(SessionsTable.COL_START_TIME_UTC).append(", ")
                .append("s.").append(SessionsTable.COL_END_TIME_UTC).append(", ")
                .append("s.").append(SessionsTable.COL_STATUS).append(", ")
                .append("s.").append(SessionsTable.COL_IS_ACTIVE).append(", ")
                .append("v.").append(VenuesTable.COL_NAME).append(", ")
                .append("v.").append(VenuesTable.COL_ZONE)
                .append(" FROM ").append(PassportEntriesTable.TABLE_NAME).append(" p ")
                .append("INNER JOIN ").append(SessionsTable.TABLE_NAME).append(" s ")
                .append("ON p.").append(PassportEntriesTable.COL_SESSION_ID)
                .append(" = s.").append(SessionsTable.COL_SESSION_ID).append(" ")
                .append("INNER JOIN ").append(VenuesTable.TABLE_NAME).append(" v ")
                .append("ON s.").append(SessionsTable.COL_VENUE_ID)
                .append(" = v.").append(VenuesTable.COL_VENUE_ID);

        if (stampedOnly) {
            sql.append(" WHERE p.").append(PassportEntriesTable.COL_IS_STAMPED).append(" = 1");
            sql.append(" ORDER BY p.").append(PassportEntriesTable.COL_STAMPED_AT_UTC)
                    .append(" DESC, s.").append(SessionsTable.COL_TITLE).append(" COLLATE NOCASE ASC");
        } else {
            sql.append(" ORDER BY p.").append(PassportEntriesTable.COL_MODIFIED_AT_UTC).append(" DESC");
        }

        List<PassportExportItem> items = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql.toString(), null)) {
            while (c.moveToNext()) {
                PassportEntry entry = readEntry(c, 0);
                items.add(new PassportExportItem(
                        entry,
                        c.getString(8),
                        c.getString(9),
                        c.getString(10),
                        c.getString(11),
                        c.getLong(12),
                        c.getLong(13),
                        c.getString(14),
                        c.getInt(15) == 1,
                        c.getString(16),
                        c.getString(17)
                ));
            }
        }
        return items;
    }

    private boolean ensureRowExists(SQLiteDatabase db, String sessionId, long nowUtc) {
        if (sessionId == null || sessionId.trim().isEmpty()) {
            return false;
        }
        ContentValues defaults = new ContentValues();
        defaults.put(PassportEntriesTable.COL_SESSION_ID, sessionId);
        defaults.put(PassportEntriesTable.COL_IS_BOOKMARKED, 0);
        defaults.put(PassportEntriesTable.COL_IS_STAMPED, 0);
        defaults.put(PassportEntriesTable.COL_PERSONAL_NOTE, "");
        defaults.put(PassportEntriesTable.COL_MODIFIED_AT_UTC, nowUtc);
        db.insertWithOnConflict(
                PassportEntriesTable.TABLE_NAME,
                null,
                defaults,
                SQLiteDatabase.CONFLICT_IGNORE
        );
        return true;
    }

    private PassportEntry readEntry(Cursor c, int offset) {
        return new PassportEntry(
                c.getLong(offset),
                c.getString(offset + 1),
                c.getInt(offset + 2) == 1,
                c.getInt(offset + 3) == 1,
                c.isNull(offset + 4) ? null : c.getLong(offset + 4),
                c.isNull(offset + 5) ? null : c.getString(offset + 5),
                c.getString(offset + 6),
                c.getLong(offset + 7)
        );
    }

    private int queryCount(String sql) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
}

