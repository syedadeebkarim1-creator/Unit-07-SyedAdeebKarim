package com.kilnstead.makersweek.database;

import com.kilnstead.makersweek.utils.Constants;

/**
 * SQLite schema contract defining the three related tables:
 * {@code venues}, {@code sessions}, and {@code passport_entries}.
 *
 * <p>Foreign keys must be enabled explicitly via {@code db.setForeignKeyConstraintsEnabled(true)}
 * inside {@code SQLiteOpenHelper.onConfigure(SQLiteDatabase)}.</p>
 */
public final class DbContract {

    public static final String DATABASE_NAME = Constants.DATABASE_NAME;
    public static final int DATABASE_VERSION = Constants.DATABASE_VERSION;

    private DbContract() {
        // Prevent instantiation.
    }

    public static final class VenuesTable {
        public static final String TABLE_NAME = "venues";

        public static final String COL_VENUE_ID = "venue_id";
        public static final String COL_NAME = "name";
        public static final String COL_ZONE = "zone";
        public static final String COL_DESCRIPTION = "description";
        public static final String COL_MAP_REFERENCE = "map_reference";
        public static final String COL_LATITUDE = "latitude";
        public static final String COL_LONGITUDE = "longitude";
        public static final String COL_OPEN_HOURS = "open_hours";
        public static final String COL_GUIDE_ASSET_PATH = "guide_asset_path";
        public static final String COL_IS_ACCESSIBLE = "is_accessible";
        public static final String COL_IS_ACTIVE = "is_active";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + COL_VENUE_ID + " TEXT PRIMARY KEY NOT NULL, "
                        + COL_NAME + " TEXT NOT NULL, "
                        + COL_ZONE + " TEXT NOT NULL, "
                        + COL_DESCRIPTION + " TEXT DEFAULT '', "
                        + COL_MAP_REFERENCE + " TEXT DEFAULT '', "
                        + COL_LATITUDE + " REAL, "
                        + COL_LONGITUDE + " REAL, "
                        + COL_OPEN_HOURS + " TEXT DEFAULT '', "
                        + COL_GUIDE_ASSET_PATH + " TEXT, "
                        + COL_IS_ACCESSIBLE + " INTEGER NOT NULL DEFAULT 0, "
                        + COL_IS_ACTIVE + " INTEGER NOT NULL DEFAULT 1"
                        + ");";

        private VenuesTable() {
        }
    }

    public static final class SessionsTable {
        public static final String TABLE_NAME = "sessions";

        public static final String COL_SESSION_ID = "session_id";
        public static final String COL_VENUE_ID = "venue_id";
        public static final String COL_TITLE = "title";
        public static final String COL_MAKER_NAME = "maker_name";
        public static final String COL_CATEGORY = "category";
        public static final String COL_DAY_LABEL = "day_label";
        public static final String COL_START_TIME_UTC = "start_time_utc";
        public static final String COL_END_TIME_UTC = "end_time_utc";
        public static final String COL_SUMMARY = "summary";
        public static final String COL_MATERIALS_NOTE = "materials_note";
        public static final String COL_STAMP_CODE_HASH = "stamp_code_hash";
        public static final String COL_STAMP_CODE_SALT = "stamp_code_salt";
        public static final String COL_STATUS = "status";
        public static final String COL_IS_ACTIVE = "is_active";
        public static final String COL_UPDATED_AT_UTC = "updated_at_utc";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + COL_SESSION_ID + " TEXT PRIMARY KEY NOT NULL, "
                        + COL_VENUE_ID + " TEXT NOT NULL, "
                        + COL_TITLE + " TEXT NOT NULL, "
                        + COL_MAKER_NAME + " TEXT NOT NULL, "
                        + COL_CATEGORY + " TEXT NOT NULL, "
                        + COL_DAY_LABEL + " TEXT NOT NULL, "
                        + COL_START_TIME_UTC + " INTEGER NOT NULL, "
                        + COL_END_TIME_UTC + " INTEGER NOT NULL, "
                        + COL_SUMMARY + " TEXT DEFAULT '', "
                        + COL_MATERIALS_NOTE + " TEXT DEFAULT '', "
                        + COL_STAMP_CODE_HASH + " TEXT, "
                        + COL_STAMP_CODE_SALT + " TEXT, "
                        + COL_STATUS + " TEXT NOT NULL DEFAULT '" + Constants.SESSION_STATUS_SCHEDULED + "', "
                        + COL_IS_ACTIVE + " INTEGER NOT NULL DEFAULT 1, "
                        + COL_UPDATED_AT_UTC + " INTEGER NOT NULL DEFAULT 0, "
                        + "FOREIGN KEY (" + COL_VENUE_ID + ") REFERENCES "
                        + VenuesTable.TABLE_NAME + "(" + VenuesTable.COL_VENUE_ID + ") "
                        + "ON UPDATE CASCADE ON DELETE RESTRICT"
                        + ");";

        public static final String SQL_INDEX_VENUE_ID =
                "CREATE INDEX idx_sessions_venue_id ON " + TABLE_NAME + "(" + COL_VENUE_ID + ");";

        public static final String SQL_INDEX_DAY_START =
                "CREATE INDEX idx_sessions_day_start ON " + TABLE_NAME
                        + "(" + COL_DAY_LABEL + ", " + COL_START_TIME_UTC + ");";

        private SessionsTable() {
        }
    }

    public static final class PassportEntriesTable {
        public static final String TABLE_NAME = "passport_entries";

        public static final String COL_ENTRY_ID = "entry_id";
        public static final String COL_SESSION_ID = "session_id";
        public static final String COL_IS_BOOKMARKED = "is_bookmarked";
        public static final String COL_IS_STAMPED = "is_stamped";
        public static final String COL_STAMPED_AT_UTC = "stamped_at_utc";
        public static final String COL_STAMP_METHOD = "stamp_method";
        public static final String COL_PERSONAL_NOTE = "personal_note";
        public static final String COL_MODIFIED_AT_UTC = "modified_at_utc";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " ("
                        + COL_ENTRY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + COL_SESSION_ID + " TEXT NOT NULL UNIQUE, "
                        + COL_IS_BOOKMARKED + " INTEGER NOT NULL DEFAULT 0, "
                        + COL_IS_STAMPED + " INTEGER NOT NULL DEFAULT 0, "
                        + COL_STAMPED_AT_UTC + " INTEGER, "
                        + COL_STAMP_METHOD + " TEXT, "
                        + COL_PERSONAL_NOTE + " TEXT NOT NULL DEFAULT '', "
                        + COL_MODIFIED_AT_UTC + " INTEGER NOT NULL, "
                        + "FOREIGN KEY (" + COL_SESSION_ID + ") REFERENCES "
                        + SessionsTable.TABLE_NAME + "(" + SessionsTable.COL_SESSION_ID + ") "
                        + "ON UPDATE CASCADE ON DELETE RESTRICT"
                        + ");";

        public static final String SQL_INDEX_FLAGS =
                "CREATE INDEX idx_passport_flags ON " + TABLE_NAME
                        + "(" + COL_IS_STAMPED + ", " + COL_IS_BOOKMARKED + ");";

        private PassportEntriesTable() {
        }
    }
}

