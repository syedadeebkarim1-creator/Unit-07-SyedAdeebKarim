package com.kilnstead.makersweek.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.kilnstead.makersweek.database.DbContract.PassportEntriesTable;
import com.kilnstead.makersweek.database.DbContract.SessionsTable;
import com.kilnstead.makersweek.database.DbContract.VenuesTable;
import com.kilnstead.makersweek.models.Session;
import com.kilnstead.makersweek.models.SessionListItem;
import com.kilnstead.makersweek.models.SyncResult;
import com.kilnstead.makersweek.models.Venue;
import com.kilnstead.makersweek.models.VenueSummary;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.PrefsManager;
import com.kilnstead.makersweek.utils.ProgrammeJsonParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Repository encapsulating SQLite reads and transactional upserts for {@code venues}
 * and {@code sessions}. Never hard-deletes rows so visitor {@code passport_entries}
 * foreign keys and earned stamps are preserved across programme updates.
 */
public class ProgrammeRepository {

    private final DatabaseHelper dbHelper;

    public ProgrammeRepository(Context context) {
        this(DatabaseHelper.getInstance(context));
    }

    public ProgrammeRepository(DatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    /**
     * Imports the bundled offline seed JSON asset if no seed has been loaded yet or if the
     * {@code venues}/{@code sessions} tables are empty. Safe to invoke off the main thread.
     */
    public SyncResult seedFromAssetsIfNeeded(Context context, PrefsManager prefs, long nowUtc) {
        if (prefs.isSeedLoaded() && countActiveVenues() > 0 && countActiveSessions() > 0) {
            return SyncResult.notModified(prefs.getProgrammeVersion(), "Offline seed already loaded.");
        }
        String json;
        try {
            json = readAssetUtf8(context, Constants.ASSET_PROGRAMME_SEED);
        } catch (IOException e) {
            return SyncResult.failed("Failed to read bundled programme seed: " + e.getMessage());
        }
        final ProgrammeJsonParser.ParsedProgramme parsed;
        try {
            parsed = ProgrammeJsonParser.parse(json, nowUtc);
        } catch (ProgrammeJsonParser.ProgrammeParseException e) {
            return SyncResult.failed("Invalid bundled programme seed: " + e.getMessage());
        }

        SyncResult result = applyProgramme(parsed);
        if (result.isSuccess()) {
            prefs.recordProgrammeApplied(
                    parsed.getProgrammeVersion(),
                    Constants.SYNC_SOURCE_BUNDLED_SEED,
                    nowUtc,
                    true
            );
            prefs.setSeedVersion(parsed.getSchemaVersion());
        }
        return result;
    }

    /**
     * Atomically upserts all venues and sessions from a validated {@link ProgrammeJsonParser.ParsedProgramme}
     * and soft-deactivates previously active rows missing from the payload.
     *
     * <p>Uses {@code insertWithOnConflict(CONFLICT_IGNORE)} + {@code update} for universal
     * compatibility with SQLite 3.8.x on API 23.</p>
     */
    public SyncResult applyProgramme(ProgrammeJsonParser.ParsedProgramme programme) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int venuesUpserted = 0;
        int sessionsUpserted = 0;
        int sessionsDeactivated = 0;

        Set<String> incomingVenueIds = new HashSet<>(programme.getVenues().size());
        Set<String> incomingSessionIds = new HashSet<>(programme.getSessions().size());

        db.beginTransaction();
        try {
            for (Venue venue : programme.getVenues()) {
                incomingVenueIds.add(venue.getVenueId());
                upsertVenue(db, venue);
                venuesUpserted++;
            }

            for (Session session : programme.getSessions()) {
                incomingSessionIds.add(session.getSessionId());
                upsertSession(db, session);
                sessionsUpserted++;
            }

            sessionsDeactivated = deactivateMissingRows(
                    db,
                    SessionsTable.TABLE_NAME,
                    SessionsTable.COL_SESSION_ID,
                    SessionsTable.COL_IS_ACTIVE,
                    incomingSessionIds
            );

            deactivateMissingRows(
                    db,
                    VenuesTable.TABLE_NAME,
                    VenuesTable.COL_VENUE_ID,
                    VenuesTable.COL_IS_ACTIVE,
                    incomingVenueIds
            );

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }

        return SyncResult.updated(
                programme.getProgrammeVersion(),
                venuesUpserted,
                sessionsUpserted,
                sessionsDeactivated,
                "Programme updated to " + programme.getProgrammeVersion() + "."
        );
    }

    /**
     * Queries programme sessions joined with hosting venue details and visitor passport state.
     */
    public List<SessionListItem> getSessionListItems(
            String searchQuery,
            String dayFilter,
            String categoryFilter,
            String venueIdFilter,
            boolean savedOnly,
            boolean includeCancelled,
            boolean includeInactive
    ) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder sql = new StringBuilder(buildSessionJoinSelect())
                .append(" WHERE 1=1");
        List<String> args = new ArrayList<>();

        if (!includeInactive) {
            sql.append(" AND s.").append(SessionsTable.COL_IS_ACTIVE).append(" = 1");
        }
        if (!includeCancelled) {
            sql.append(" AND s.").append(SessionsTable.COL_STATUS).append(" != ?");
            args.add(Constants.SESSION_STATUS_CANCELLED);
        }
        if (savedOnly) {
            sql.append(" AND IFNULL(p.").append(PassportEntriesTable.COL_IS_BOOKMARKED).append(", 0) = 1");
        }
        if (isNonBlank(dayFilter)) {
            sql.append(" AND s.").append(SessionsTable.COL_DAY_LABEL).append(" = ?");
            args.add(dayFilter.trim());
        }
        if (isNonBlank(categoryFilter)) {
            sql.append(" AND s.").append(SessionsTable.COL_CATEGORY).append(" = ?");
            args.add(categoryFilter.trim());
        }
        if (isNonBlank(venueIdFilter)) {
            sql.append(" AND s.").append(SessionsTable.COL_VENUE_ID).append(" = ?");
            args.add(venueIdFilter.trim());
        }
        if (isNonBlank(searchQuery)) {
            String pattern = "%" + searchQuery.trim() + "%";
            sql.append(" AND (s.").append(SessionsTable.COL_TITLE).append(" LIKE ?")
                    .append(" OR s.").append(SessionsTable.COL_MAKER_NAME).append(" LIKE ?")
                    .append(" OR s.").append(SessionsTable.COL_CATEGORY).append(" LIKE ?")
                    .append(" OR v.").append(VenuesTable.COL_NAME).append(" LIKE ?)");
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
        }

        sql.append(" ORDER BY s.").append(SessionsTable.COL_START_TIME_UTC)
                .append(" ASC, s.").append(SessionsTable.COL_TITLE).append(" COLLATE NOCASE ASC");

        List<SessionListItem> results = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                results.add(readSessionListItem(c));
            }
        }
        return results;
    }

    /**
     * Fetches a single session with venue details and visitor passport state, or {@code null}.
     */
    public SessionListItem getSessionDetailItem(String sessionId) {
        if (!isNonBlank(sessionId)) {
            return null;
        }
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = buildSessionJoinSelect()
                + " WHERE s." + SessionsTable.COL_SESSION_ID + " = ? LIMIT 1";
        try (Cursor c = db.rawQuery(sql, new String[]{sessionId})) {
            return c.moveToFirst() ? readSessionListItem(c) : null;
        }
    }

    /**
     * Returns venues paired with their active session count (including zero-session venues).
     */
    public List<VenueSummary> getVenueSummaries(boolean includeInactive) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder sql = new StringBuilder()
                .append("SELECT v.").append(VenuesTable.COL_VENUE_ID)
                .append(", v.").append(VenuesTable.COL_NAME)
                .append(", v.").append(VenuesTable.COL_ZONE)
                .append(", v.").append(VenuesTable.COL_DESCRIPTION)
                .append(", v.").append(VenuesTable.COL_MAP_REFERENCE)
                .append(", v.").append(VenuesTable.COL_LATITUDE)
                .append(", v.").append(VenuesTable.COL_LONGITUDE)
                .append(", v.").append(VenuesTable.COL_OPEN_HOURS)
                .append(", v.").append(VenuesTable.COL_GUIDE_ASSET_PATH)
                .append(", v.").append(VenuesTable.COL_IS_ACCESSIBLE)
                .append(", v.").append(VenuesTable.COL_IS_ACTIVE)
                .append(", COUNT(s.").append(SessionsTable.COL_SESSION_ID).append(") AS active_count")
                .append(" FROM ").append(VenuesTable.TABLE_NAME).append(" v")
                .append(" LEFT JOIN ").append(SessionsTable.TABLE_NAME).append(" s")
                .append(" ON s.").append(SessionsTable.COL_VENUE_ID).append(" = v.").append(VenuesTable.COL_VENUE_ID)
                .append(" AND s.").append(SessionsTable.COL_IS_ACTIVE).append(" = 1");
        if (!includeInactive) {
            sql.append(" WHERE v.").append(VenuesTable.COL_IS_ACTIVE).append(" = 1");
        }
        sql.append(" GROUP BY v.").append(VenuesTable.COL_VENUE_ID)
                .append(" ORDER BY v.").append(VenuesTable.COL_NAME).append(" COLLATE NOCASE ASC");

        List<VenueSummary> summaries = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql.toString(), null)) {
            while (c.moveToNext()) {
                Venue venue = readVenue(c, 0);
                int count = c.getInt(11);
                summaries.add(new VenueSummary(venue, count));
            }
        }
        return summaries;
    }

    /**
     * Fetches a single venue by ID, or {@code null} if not found.
     */
    public Venue getVenueById(String venueId) {
        if (!isNonBlank(venueId)) {
            return null;
        }
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT "
                + VenuesTable.COL_VENUE_ID + ", "
                + VenuesTable.COL_NAME + ", "
                + VenuesTable.COL_ZONE + ", "
                + VenuesTable.COL_DESCRIPTION + ", "
                + VenuesTable.COL_MAP_REFERENCE + ", "
                + VenuesTable.COL_LATITUDE + ", "
                + VenuesTable.COL_LONGITUDE + ", "
                + VenuesTable.COL_OPEN_HOURS + ", "
                + VenuesTable.COL_GUIDE_ASSET_PATH + ", "
                + VenuesTable.COL_IS_ACCESSIBLE + ", "
                + VenuesTable.COL_IS_ACTIVE
                + " FROM " + VenuesTable.TABLE_NAME
                + " WHERE " + VenuesTable.COL_VENUE_ID + " = ? LIMIT 1";
        try (Cursor c = db.rawQuery(sql, new String[]{venueId})) {
            return c.moveToFirst() ? readVenue(c, 0) : null;
        }
    }

    public List<String> getDistinctDays() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT " + SessionsTable.COL_DAY_LABEL
                + " FROM " + SessionsTable.TABLE_NAME
                + " WHERE " + SessionsTable.COL_IS_ACTIVE + " = 1"
                + " GROUP BY " + SessionsTable.COL_DAY_LABEL
                + " ORDER BY MIN(" + SessionsTable.COL_START_TIME_UTC + ") ASC";
        List<String> days = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                days.add(c.getString(0));
            }
        }
        return days;
    }

    public List<String> getDistinctCategories() {
        return queryDistinctColumn(
                "SELECT DISTINCT " + SessionsTable.COL_CATEGORY
                        + " FROM " + SessionsTable.TABLE_NAME
                        + " WHERE " + SessionsTable.COL_IS_ACTIVE + " = 1"
                        + " ORDER BY " + SessionsTable.COL_CATEGORY + " COLLATE NOCASE ASC"
        );
    }

    public int countActiveVenues() {
        return querySingleInt(
                "SELECT COUNT(*) FROM " + VenuesTable.TABLE_NAME
                        + " WHERE " + VenuesTable.COL_IS_ACTIVE + " = 1"
        );
    }

    public int countActiveSessions() {
        return querySingleInt(
                "SELECT COUNT(*) FROM " + SessionsTable.TABLE_NAME
                        + " WHERE " + SessionsTable.COL_IS_ACTIVE + " = 1"
        );
    }

    private void upsertVenue(SQLiteDatabase db, Venue venue) {
        ContentValues values = new ContentValues();
        values.put(VenuesTable.COL_VENUE_ID, venue.getVenueId());
        values.put(VenuesTable.COL_NAME, venue.getName());
        values.put(VenuesTable.COL_ZONE, venue.getZone());
        values.put(VenuesTable.COL_DESCRIPTION, venue.getDescription());
        values.put(VenuesTable.COL_MAP_REFERENCE, venue.getMapReference());
        if (venue.getLatitude() != null && venue.getLongitude() != null) {
            values.put(VenuesTable.COL_LATITUDE, venue.getLatitude());
            values.put(VenuesTable.COL_LONGITUDE, venue.getLongitude());
        } else {
            values.putNull(VenuesTable.COL_LATITUDE);
            values.putNull(VenuesTable.COL_LONGITUDE);
        }
        values.put(VenuesTable.COL_OPEN_HOURS, venue.getOpenHours());
        if (venue.getGuideAssetPath() != null) {
            values.put(VenuesTable.COL_GUIDE_ASSET_PATH, venue.getGuideAssetPath());
        } else {
            values.putNull(VenuesTable.COL_GUIDE_ASSET_PATH);
        }
        values.put(VenuesTable.COL_IS_ACCESSIBLE, venue.isAccessible() ? 1 : 0);
        values.put(VenuesTable.COL_IS_ACTIVE, venue.isActive() ? 1 : 0);

        long inserted = db.insertWithOnConflict(
                VenuesTable.TABLE_NAME,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
        );
        if (inserted == -1L) {
            values.remove(VenuesTable.COL_VENUE_ID);
            db.update(
                    VenuesTable.TABLE_NAME,
                    values,
                    VenuesTable.COL_VENUE_ID + " = ?",
                    new String[]{venue.getVenueId()}
            );
        }
    }

    private void upsertSession(SQLiteDatabase db, Session session) {
        ContentValues values = new ContentValues();
        values.put(SessionsTable.COL_SESSION_ID, session.getSessionId());
        values.put(SessionsTable.COL_VENUE_ID, session.getVenueId());
        values.put(SessionsTable.COL_TITLE, session.getTitle());
        values.put(SessionsTable.COL_MAKER_NAME, session.getMakerName());
        values.put(SessionsTable.COL_CATEGORY, session.getCategory());
        values.put(SessionsTable.COL_DAY_LABEL, session.getDayLabel());
        values.put(SessionsTable.COL_START_TIME_UTC, session.getStartTimeUtc());
        values.put(SessionsTable.COL_END_TIME_UTC, session.getEndTimeUtc());
        values.put(SessionsTable.COL_SUMMARY, session.getSummary());
        values.put(SessionsTable.COL_MATERIALS_NOTE, session.getMaterialsNote());
        if (session.getStampCodeHash() != null) {
            values.put(SessionsTable.COL_STAMP_CODE_HASH, session.getStampCodeHash());
        } else {
            values.putNull(SessionsTable.COL_STAMP_CODE_HASH);
        }
        if (session.getStampCodeSalt() != null) {
            values.put(SessionsTable.COL_STAMP_CODE_SALT, session.getStampCodeSalt());
        } else {
            values.putNull(SessionsTable.COL_STAMP_CODE_SALT);
        }
        values.put(SessionsTable.COL_STATUS, session.getStatus());
        values.put(SessionsTable.COL_IS_ACTIVE, session.isActive() ? 1 : 0);
        values.put(SessionsTable.COL_UPDATED_AT_UTC, session.getUpdatedAtUtc());

        long inserted = db.insertWithOnConflict(
                SessionsTable.TABLE_NAME,
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
        );
        if (inserted == -1L) {
            values.remove(SessionsTable.COL_SESSION_ID);
            db.update(
                    SessionsTable.TABLE_NAME,
                    values,
                    SessionsTable.COL_SESSION_ID + " = ?",
                    new String[]{session.getSessionId()}
            );
        }
    }

    private int deactivateMissingRows(
            SQLiteDatabase db,
            String tableName,
            String idColumn,
            String activeColumn,
            Set<String> keepIds
    ) {
        int deactivated = 0;
        List<String> toDeactivate = new ArrayList<>();
        String sql = "SELECT " + idColumn + " FROM " + tableName + " WHERE " + activeColumn + " = 1";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                String existingId = c.getString(0);
                if (!keepIds.contains(existingId)) {
                    toDeactivate.add(existingId);
                }
            }
        }
        ContentValues inactiveValues = new ContentValues();
        inactiveValues.put(activeColumn, 0);
        for (String id : toDeactivate) {
            deactivated += db.update(tableName, inactiveValues, idColumn + " = ?", new String[]{id});
        }
        return deactivated;
    }

    private String buildSessionJoinSelect() {
        return "SELECT "
                + "s." + SessionsTable.COL_SESSION_ID + ", "
                + "s." + SessionsTable.COL_VENUE_ID + ", "
                + "s." + SessionsTable.COL_TITLE + ", "
                + "s." + SessionsTable.COL_MAKER_NAME + ", "
                + "s." + SessionsTable.COL_CATEGORY + ", "
                + "s." + SessionsTable.COL_DAY_LABEL + ", "
                + "s." + SessionsTable.COL_START_TIME_UTC + ", "
                + "s." + SessionsTable.COL_END_TIME_UTC + ", "
                + "s." + SessionsTable.COL_SUMMARY + ", "
                + "s." + SessionsTable.COL_MATERIALS_NOTE + ", "
                + "s." + SessionsTable.COL_STAMP_CODE_HASH + ", "
                + "s." + SessionsTable.COL_STAMP_CODE_SALT + ", "
                + "s." + SessionsTable.COL_STATUS + ", "
                + "s." + SessionsTable.COL_IS_ACTIVE + ", "
                + "s." + SessionsTable.COL_UPDATED_AT_UTC + ", "
                + "v." + VenuesTable.COL_NAME + ", "
                + "v." + VenuesTable.COL_ZONE + ", "
                + "v." + VenuesTable.COL_GUIDE_ASSET_PATH + ", "
                + "IFNULL(p." + PassportEntriesTable.COL_IS_BOOKMARKED + ", 0), "
                + "IFNULL(p." + PassportEntriesTable.COL_IS_STAMPED + ", 0), "
                + "p." + PassportEntriesTable.COL_STAMPED_AT_UTC + ", "
                + "p." + PassportEntriesTable.COL_STAMP_METHOD + ", "
                + "IFNULL(p." + PassportEntriesTable.COL_PERSONAL_NOTE + ", '') "
                + "FROM " + SessionsTable.TABLE_NAME + " s "
                + "INNER JOIN " + VenuesTable.TABLE_NAME + " v "
                + "ON s." + SessionsTable.COL_VENUE_ID + " = v." + VenuesTable.COL_VENUE_ID + " "
                + "LEFT JOIN " + PassportEntriesTable.TABLE_NAME + " p "
                + "ON s." + SessionsTable.COL_SESSION_ID + " = p." + PassportEntriesTable.COL_SESSION_ID;
    }

    private SessionListItem readSessionListItem(Cursor c) {
        Session session = new Session(
                c.getString(0),
                c.getString(1),
                c.getString(2),
                c.getString(3),
                c.getString(4),
                c.getString(5),
                c.getLong(6),
                c.getLong(7),
                c.getString(8),
                c.getString(9),
                c.isNull(10) ? null : c.getString(10),
                c.isNull(11) ? null : c.getString(11),
                c.getString(12),
                c.getInt(13) == 1,
                c.getLong(14)
        );
        return new SessionListItem(
                session,
                c.getString(15),
                c.getString(16),
                c.isNull(17) ? null : c.getString(17),
                c.getInt(18) == 1,
                c.getInt(19) == 1,
                c.isNull(20) ? null : c.getLong(20),
                c.isNull(21) ? null : c.getString(21),
                c.getString(22)
        );
    }

    private Venue readVenue(Cursor c, int offset) {
        return new Venue(
                c.getString(offset),
                c.getString(offset + 1),
                c.getString(offset + 2),
                c.getString(offset + 3),
                c.getString(offset + 4),
                c.isNull(offset + 5) ? null : c.getDouble(offset + 5),
                c.isNull(offset + 6) ? null : c.getDouble(offset + 6),
                c.getString(offset + 7),
                c.isNull(offset + 8) ? null : c.getString(offset + 8),
                c.getInt(offset + 9) == 1,
                c.getInt(offset + 10) == 1
        );
    }

    private List<String> queryDistinctColumn(String sql) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<String> values = new ArrayList<>();
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                values.add(c.getString(0));
            }
        }
        return values;
    }

    private int querySingleInt(String sql) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, null)) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    private static boolean isNonBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String readAssetUtf8(Context context, String assetPath) throws IOException {
        try (InputStream is = context.getAssets().open(assetPath);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = is.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
