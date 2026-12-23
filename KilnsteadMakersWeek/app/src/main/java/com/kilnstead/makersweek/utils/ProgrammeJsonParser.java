package com.kilnstead.makersweek.utils;

import com.kilnstead.makersweek.models.Session;
import com.kilnstead.makersweek.models.Venue;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Parses and validates programme JSON payloads (both bundled offline seed assets and HTTPS
 * feed responses) using Android's built-in {@code org.json} classes.
 *
 * <p>All validation completes in memory before callers open a SQLite write transaction.</p>
 */
public final class ProgrammeJsonParser {

    public static final int SUPPORTED_SCHEMA_VERSION = 1;

    private ProgrammeJsonParser() {
        // Prevent instantiation.
    }

    /**
     * Parses and strictly validates a programme JSON string.
     *
     * @param json      raw UTF-8 JSON payload
     * @param nowUtc    timestamp applied to {@link Session#getUpdatedAtUtc()}
     * @return immutable {@link ParsedProgramme} ready for transactional SQLite upsert
     * @throws ProgrammeParseException if the payload is oversized, malformed, or fails validation
     */
    public static ParsedProgramme parse(String json, long nowUtc) throws ProgrammeParseException {
        if (json == null || json.trim().isEmpty()) {
            throw new ProgrammeParseException("Programme JSON payload is empty.");
        }
        byte[] utf8Bytes = json.getBytes(StandardCharsets.UTF_8);
        if (utf8Bytes.length > Constants.MAX_PROGRAMME_PAYLOAD_BYTES) {
            throw new ProgrammeParseException("Programme JSON payload exceeds maximum allowed size.");
        }

        final JSONObject root;
        try {
            root = new JSONObject(json);
        } catch (JSONException e) {
            throw new ProgrammeParseException("Malformed JSON syntax: " + e.getMessage(), e);
        }

        if (!root.has("schema_version") || root.isNull("schema_version")) {
            throw new ProgrammeParseException("Missing required field: schema_version.");
        }
        int schemaVersion = readStrictInt(root, "schema_version", "root");
        if (schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            throw new ProgrammeParseException("Unsupported schema_version: " + schemaVersion);
        }

        String programmeVersion = requireNonBlankString(root, "programme_version", "root");
        boolean isSampleData = readOptionalBoolean(root, "is_sample_data", false, "root");

        JSONArray venuesArray = requireNonEmptyArray(root, "venues");
        JSONArray sessionsArray = requireNonEmptyArray(root, "sessions");

        List<Venue> venues = parseVenues(venuesArray);
        Set<String> venueIds = new HashSet<>(venues.size());
        for (Venue venue : venues) {
            venueIds.add(venue.getVenueId());
        }

        List<Session> sessions = parseSessions(sessionsArray, venueIds, nowUtc);
        return new ParsedProgramme(schemaVersion, programmeVersion, isSampleData, venues, sessions);
    }

    private static List<Venue> parseVenues(JSONArray venuesArray) throws ProgrammeParseException {
        List<Venue> venues = new ArrayList<>(venuesArray.length());
        Set<String> seenIds = new HashSet<>(venuesArray.length());

        for (int i = 0; i < venuesArray.length(); i++) {
            String context = "venues[" + i + "]";
            JSONObject obj = requireObject(venuesArray, i, context);

            String venueId = requireNonBlankString(obj, "venue_id", context);
            if (!seenIds.add(venueId)) {
                throw new ProgrammeParseException("Duplicate venue_id: " + venueId);
            }
            String name = requireNonBlankString(obj, "name", context);
            String zone = requireNonBlankString(obj, "zone", context);
            String description = readOptionalString(obj, "description", "", context);
            String mapReference = readOptionalString(obj, "map_reference", "", context);
            String openHours = readOptionalString(obj, "open_hours", "", context);
            String guideAssetPath = readNullableString(obj, "guide_asset_path", context);
            if (guideAssetPath != null && !isSafeGuideAssetPath(guideAssetPath)) {
                throw new ProgrammeParseException(
                        context + ": invalid guide_asset_path '" + guideAssetPath + "'."
                );
            }
            boolean isAccessible = readOptionalBoolean(obj, "is_accessible", false, context);
            boolean isActive = readOptionalBoolean(obj, "is_active", true, context);

            Double latitude = readNullableCoordinate(obj, "latitude", -90.0, 90.0, context);
            Double longitude = readNullableCoordinate(obj, "longitude", -180.0, 180.0, context);
            if ((latitude == null) != (longitude == null)) {
                throw new ProgrammeParseException(
                        context + ": latitude and longitude must both be provided or both be null."
                );
            }

            venues.add(new Venue(
                    venueId,
                    name,
                    zone,
                    description,
                    mapReference,
                    latitude,
                    longitude,
                    openHours,
                    guideAssetPath,
                    isAccessible,
                    isActive
            ));
        }
        return venues;
    }

    private static List<Session> parseSessions(
            JSONArray sessionsArray,
            Set<String> validVenueIds,
            long nowUtc
    ) throws ProgrammeParseException {
        List<Session> sessions = new ArrayList<>(sessionsArray.length());
        Set<String> seenIds = new HashSet<>(sessionsArray.length());

        for (int i = 0; i < sessionsArray.length(); i++) {
            String context = "sessions[" + i + "]";
            JSONObject obj = requireObject(sessionsArray, i, context);

            String sessionId = requireNonBlankString(obj, "session_id", context);
            if (!seenIds.add(sessionId)) {
                throw new ProgrammeParseException("Duplicate session_id: " + sessionId);
            }
            String venueId = requireNonBlankString(obj, "venue_id", context);
            if (!validVenueIds.contains(venueId)) {
                throw new ProgrammeParseException(
                        context + ": venue_id '" + venueId + "' does not match any venue in payload."
                );
            }

            String title = requireNonBlankString(obj, "title", context);
            String makerName = requireNonBlankString(obj, "maker_name", context);
            String category = requireNonBlankString(obj, "category", context);
            String dayLabel = requireNonBlankString(obj, "day_label", context);

            String startIso = requireNonBlankString(obj, "start_time_utc", context);
            String endIso = requireNonBlankString(obj, "end_time_utc", context);
            Long startUtc = DateTimeUtils.parseIsoUtcToMillis(startIso);
            Long endUtc = DateTimeUtils.parseIsoUtcToMillis(endIso);
            if (startUtc == null) {
                throw new ProgrammeParseException(context + ": invalid start_time_utc '" + startIso + "'.");
            }
            if (endUtc == null) {
                throw new ProgrammeParseException(context + ": invalid end_time_utc '" + endIso + "'.");
            }
            if (endUtc < startUtc) {
                throw new ProgrammeParseException(context + ": end_time_utc precedes start_time_utc.");
            }

            String summary = readOptionalString(obj, "summary", "", context);
            String materialsNote = readOptionalString(obj, "materials_note", "", context);

            String stampCodeHash = readNullableString(obj, "stamp_code_hash", context);
            String stampCodeSalt = readNullableString(obj, "stamp_code_salt", context);
            if ((stampCodeHash == null) != (stampCodeSalt == null)) {
                throw new ProgrammeParseException(
                        context + ": stamp_code_hash and stamp_code_salt must both be provided or both be null."
                );
            }
            if (stampCodeHash != null) {
                String normalizedHash = stampCodeHash.trim().toLowerCase(Locale.ROOT);
                if (!isValidSha256Hex(normalizedHash)) {
                    throw new ProgrammeParseException(
                            context + ": stamp_code_hash must be 64 hexadecimal characters."
                    );
                }
                stampCodeHash = normalizedHash;
            }

            String status = readOptionalString(obj, "status", Constants.SESSION_STATUS_SCHEDULED, context)
                    .toUpperCase(Locale.ROOT);
            if (!isValidStatus(status)) {
                throw new ProgrammeParseException(context + ": invalid session status '" + status + "'.");
            }

            boolean isActive = readOptionalBoolean(obj, "is_active", true, context);

            sessions.add(new Session(
                    sessionId,
                    venueId,
                    title,
                    makerName,
                    category,
                    dayLabel,
                    startUtc,
                    endUtc,
                    summary,
                    materialsNote,
                    stampCodeHash,
                    stampCodeSalt,
                    status,
                    isActive,
                    nowUtc
            ));
        }
        return sessions;
    }

    private static JSONArray requireNonEmptyArray(JSONObject root, String key)
            throws ProgrammeParseException {
        if (!root.has(key) || root.isNull(key)) {
            throw new ProgrammeParseException("Missing required array: " + key + ".");
        }
        Object value = root.opt(key);
        if (!(value instanceof JSONArray)) {
            throw new ProgrammeParseException("Field '" + key + "' must be a JSON array.");
        }
        JSONArray array = (JSONArray) value;
        if (array.length() == 0) {
            throw new ProgrammeParseException("Array '" + key + "' must not be empty.");
        }
        return array;
    }

    private static JSONObject requireObject(JSONArray array, int index, String context)
            throws ProgrammeParseException {
        Object value = array.opt(index);
        if (!(value instanceof JSONObject)) {
            throw new ProgrammeParseException(context + " must be a JSON object.");
        }
        return (JSONObject) value;
    }

    private static String requireNonBlankString(JSONObject obj, String key, String context)
            throws ProgrammeParseException {
        if (!obj.has(key) || obj.isNull(key)) {
            throw new ProgrammeParseException(context + ": missing required field '" + key + "'.");
        }
        Object raw = obj.opt(key);
        if (!(raw instanceof String)) {
            throw new ProgrammeParseException(context + ": field '" + key + "' must be a string.");
        }
        String value = ((String) raw).trim();
        if (value.isEmpty()) {
            throw new ProgrammeParseException(context + ": field '" + key + "' must not be blank.");
        }
        return value;
    }

    private static String readOptionalString(
            JSONObject obj,
            String key,
            String defaultValue,
            String context
    ) throws ProgrammeParseException {
        if (!obj.has(key) || obj.isNull(key)) {
            return defaultValue;
        }
        Object raw = obj.opt(key);
        if (!(raw instanceof String)) {
            throw new ProgrammeParseException(context + ": field '" + key + "' must be a string.");
        }
        return ((String) raw).trim();
    }

    private static String readNullableString(JSONObject obj, String key, String context)
            throws ProgrammeParseException {
        if (!obj.has(key) || obj.isNull(key)) {
            return null;
        }
        Object raw = obj.opt(key);
        if (!(raw instanceof String)) {
            throw new ProgrammeParseException(context + ": field '" + key + "' must be a string or null.");
        }
        String value = ((String) raw).trim();
        return value.isEmpty() ? null : value;
    }

    private static int readStrictInt(JSONObject obj, String key, String context)
            throws ProgrammeParseException {
        Object raw = obj.opt(key);
        if (raw instanceof Integer || raw instanceof Short || raw instanceof Byte) {
            return ((Number) raw).intValue();
        }
        if (raw instanceof Long) {
            long asLong = (Long) raw;
            if (asLong < Integer.MIN_VALUE || asLong > Integer.MAX_VALUE) {
                throw new ProgrammeParseException(context + ": field '" + key + "' is out of integer range.");
            }
            return (int) asLong;
        }
        throw new ProgrammeParseException(context + ": field '" + key + "' must be an integer.");
    }

    private static boolean readOptionalBoolean(
            JSONObject obj,
            String key,
            boolean defaultValue,
            String context
    ) throws ProgrammeParseException {
        if (!obj.has(key) || obj.isNull(key)) {
            return defaultValue;
        }
        Object raw = obj.opt(key);
        if (!(raw instanceof Boolean)) {
            throw new ProgrammeParseException(context + ": field '" + key + "' must be a boolean.");
        }
        return (Boolean) raw;
    }

    private static Double readNullableCoordinate(
            JSONObject obj,
            String key,
            double min,
            double max,
            String context
    ) throws ProgrammeParseException {
        if (!obj.has(key) || obj.isNull(key)) {
            return null;
        }
        Object raw = obj.opt(key);
        if (!(raw instanceof Number)) {
            throw new ProgrammeParseException(context + ": field '" + key + "' must be a number or null.");
        }
        double value = ((Number) raw).doubleValue();
        if (Double.isNaN(value) || Double.isInfinite(value) || value < min || value > max) {
            throw new ProgrammeParseException(
                    context + ": field '" + key + "' is out of valid range [" + min + ", " + max + "]."
            );
        }
        return value;
    }

    private static boolean isValidStatus(String status) {
        return Constants.SESSION_STATUS_SCHEDULED.equals(status)
                || Constants.SESSION_STATUS_CANCELLED.equals(status)
                || Constants.SESSION_STATUS_RESCHEDULED.equals(status);
    }

    private static boolean isSafeGuideAssetPath(String path) {
        if (!path.startsWith("guides/") || path.contains("..") || path.contains("\\")) {
            return false;
        }
        int hashIndex = path.indexOf('#');
        String filePart = hashIndex >= 0 ? path.substring(0, hashIndex) : path;
        if (hashIndex >= 0 && path.indexOf('#', hashIndex + 1) >= 0) {
            return false;
        }
        if (!filePart.endsWith(".html") && !filePart.endsWith(".htm")) {
            return false;
        }
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            boolean safe = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '.' || c == '_' || c == '/' || c == '-' || c == '#';
            if (!safe) {
                return false;
            }
        }
        return true;
    }

    private static boolean isValidSha256Hex(String value) {
        if (value.length() != 64) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (Character.digit(value.charAt(i), 16) == -1) {
                return false;
            }
        }
        return true;
    }

    /**
     * Immutable parsed programme container returned by {@link #parse(String, long)}.
     */
    public static final class ParsedProgramme {
        private final int schemaVersion;
        private final String programmeVersion;
        private final boolean sampleData;
        private final List<Venue> venues;
        private final List<Session> sessions;

        public ParsedProgramme(
                int schemaVersion,
                String programmeVersion,
                boolean sampleData,
                List<Venue> venues,
                List<Session> sessions
        ) {
            this.schemaVersion = schemaVersion;
            this.programmeVersion = programmeVersion;
            this.sampleData = sampleData;
            this.venues = Collections.unmodifiableList(new ArrayList<>(venues));
            this.sessions = Collections.unmodifiableList(new ArrayList<>(sessions));
        }

        public int getSchemaVersion() {
            return schemaVersion;
        }

        public String getProgrammeVersion() {
            return programmeVersion;
        }

        public boolean isSampleData() {
            return sampleData;
        }

        public List<Venue> getVenues() {
            return venues;
        }

        public List<Session> getSessions() {
            return sessions;
        }
    }

    /**
     * Thrown when a programme JSON payload cannot be parsed or fails schema validation.
     */
    public static final class ProgrammeParseException extends Exception {
        public ProgrammeParseException(String message) {
            super(message);
        }

        public ProgrammeParseException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

