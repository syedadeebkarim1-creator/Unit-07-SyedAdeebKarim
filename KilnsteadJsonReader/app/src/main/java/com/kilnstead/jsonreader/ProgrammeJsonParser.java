package com.kilnstead.jsonreader;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Parses and strictly validates programme-update JSON using Android's built-in
 * {@link JSONObject} and {@link JSONArray} APIs (zero external JSON libraries).
 */
public final class ProgrammeJsonParser {

    private static final Set<String> VALID_VENUES =
            new HashSet<>(Arrays.asList("V1", "V2", "V3", "V4"));

    private ProgrammeJsonParser() {
        // Prevent instantiation.
    }

    /**
     * Parses a programme-update JSON string into a validated {@link ProgrammeUpdate}.
     *
     * @throws ProgrammeParseException on blank input, invalid syntax, missing fields, or bad values
     */
    public static ProgrammeUpdate parse(String json) throws ProgrammeParseException {
        if (json == null || json.trim().isEmpty()) {
            throw new ProgrammeParseException("JSON input is empty.");
        }

        final JSONObject root;
        try {
            root = new JSONObject(json);
        } catch (JSONException e) {
            throw new ProgrammeParseException("Invalid JSON syntax: " + e.getMessage(), e);
        }

        String festival = requireString(root, "festival", "root");
        String version = requireString(root, "version", "root");
        String updated = requireString(root, "updated", "root");

        if (!root.has("sessions") || root.isNull("sessions")) {
            throw new ProgrammeParseException("Missing required array: sessions.");
        }
        Object rawSessions = root.opt("sessions");
        if (!(rawSessions instanceof JSONArray)) {
            throw new ProgrammeParseException("Field 'sessions' must be a JSON array.");
        }

        JSONArray sessionsArray = (JSONArray) rawSessions;
        if (sessionsArray.length() == 0) {
            throw new ProgrammeParseException("Array 'sessions' must not be empty.");
        }

        List<ProgrammeSession> sessions = new ArrayList<>(sessionsArray.length());
        Set<String> seenIds = new HashSet<>(sessionsArray.length());

        for (int i = 0; i < sessionsArray.length(); i++) {
            String context = "sessions[" + i + "]";
            Object rawItem = sessionsArray.opt(i);
            if (!(rawItem instanceof JSONObject)) {
                throw new ProgrammeParseException(context + " must be a JSON object.");
            }
            JSONObject obj = (JSONObject) rawItem;

            String id = requireString(obj, "id", context);
            if (!seenIds.add(id)) {
                throw new ProgrammeParseException(context + ": duplicate session id '" + id + "'.");
            }
            String title = requireString(obj, "title", context);
            String maker = requireString(obj, "maker", context);
            String venue = requireString(obj, "venue", context);
            if (!VALID_VENUES.contains(venue)) {
                throw new ProgrammeParseException(
                        context + ": venue '" + venue + "' must be one of V1, V2, V3, V4."
                );
            }
            String start = requireString(obj, "start", context);
            int minutes = requireInt(obj, "minutes", context);
            if (minutes <= 0) {
                throw new ProgrammeParseException(context + ": field 'minutes' must be greater than 0.");
            }
            String lang = requireString(obj, "lang", context);
            int seats = requireInt(obj, "seats", context);
            if (seats < 0) {
                throw new ProgrammeParseException(context + ": field 'seats' must be 0 or greater.");
            }
            String stampCode = requireString(obj, "stampCode", context);
            String access = requireString(obj, "access", context);

            sessions.add(new ProgrammeSession(
                    id, title, maker, venue, start, minutes, lang, seats, stampCode, access
            ));
        }

        return new ProgrammeUpdate(festival, version, updated, sessions);
    }

    private static String requireString(JSONObject obj, String key, String context)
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

    private static int requireInt(JSONObject obj, String key, String context)
            throws ProgrammeParseException {
        if (!obj.has(key) || obj.isNull(key)) {
            throw new ProgrammeParseException(context + ": missing required field '" + key + "'.");
        }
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

    /**
     * Checked exception thrown when a programme-update JSON payload fails parsing or validation.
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

