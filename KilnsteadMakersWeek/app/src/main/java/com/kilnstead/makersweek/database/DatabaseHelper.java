package com.kilnstead.makersweek.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * {@link SQLiteOpenHelper} managing the Kilnstead Makers Week SQLite database with
 * exactly three related tables: {@code venues}, {@code sessions}, and {@code passport_entries}.
 *
 * <p>Foreign-key constraints are enabled explicitly in {@link #onConfigure(SQLiteDatabase)}.</p>
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static volatile DatabaseHelper instance;

    /**
     * Returns the application-scoped singleton instance targeting the default database file.
     */
    public static DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DatabaseHelper.class) {
                if (instance == null) {
                    instance = new DatabaseHelper(
                            context.getApplicationContext(),
                            DbContract.DATABASE_NAME
                    );
                }
            }
        }
        return instance;
    }

    /**
     * Creates a helper targeting the specified database name.
     * Pass a unique name (or {@code null} for in-memory) in instrumented tests to isolate data.
     */
    public DatabaseHelper(Context context, String databaseName) {
        super(context, databaseName, null, DbContract.DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Enforces FOREIGN KEY constraints across API 23+ (disabled by default in SQLite).
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(DbContract.VenuesTable.SQL_CREATE);
        db.execSQL(DbContract.SessionsTable.SQL_CREATE);
        db.execSQL(DbContract.PassportEntriesTable.SQL_CREATE);

        db.execSQL(DbContract.SessionsTable.SQL_INDEX_VENUE_ID);
        db.execSQL(DbContract.SessionsTable.SQL_INDEX_DAY_START);
        db.execSQL(DbContract.PassportEntriesTable.SQL_INDEX_FLAGS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 is the initial schema.
        // Future migrations must alter tables incrementally to preserve user passport_entries.
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Intentionally fails with SQLiteException via super instead of dropping tables,
        // ensuring existing user passport_entries are never erased by a downgrade.
        super.onDowngrade(db, oldVersion, newVersion);
    }
}

