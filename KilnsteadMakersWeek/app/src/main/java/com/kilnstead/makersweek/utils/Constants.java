package com.kilnstead.makersweek.utils;

/**
 * Shared application-wide constants for Kilnstead Makers Week.
 * Contains no Android framework dependencies so it can be reused in unit tests.
 */
public final class Constants {

    private Constants() {
        // Prevent instantiation.
    }

    // --- Database ---
    public static final String DATABASE_NAME = "kilnstead_makers_week.db";
    public static final int DATABASE_VERSION = 1;

    // --- SharedPreferences ---
    public static final String PREFS_NAME = "kilnstead_makers_week_prefs";
    public static final String PREF_SEED_LOADED = "pref_seed_loaded";
    public static final String PREF_SEED_VERSION = "pref_seed_version";
    public static final String PREF_PROGRAMME_VERSION = "pref_programme_version";
    public static final String PREF_LAST_SYNC_UTC = "pref_last_sync_utc";
    public static final String PREF_SYNC_SOURCE = "pref_sync_source";
    public static final String PREF_HTTP_ETAG = "pref_http_etag";
    public static final String PREF_HTTP_LAST_MODIFIED = "pref_http_last_modified";
    public static final String PREF_WIFI_ONLY_SYNC = "pref_wifi_only_sync";
    public static final String PREF_VISITOR_NAME = "pref_visitor_name";
    public static final String PREF_VISITOR_EMAIL = "pref_visitor_email";
    public static final String PREF_THEME_MODE = "pref_theme_mode";
    public static final String PREF_SHOW_CANCELLED = "pref_show_cancelled";
    public static final String PREF_PASSPORT_GOAL = "pref_passport_goal";

    public static final int DEFAULT_PASSPORT_GOAL = 5;

    // --- Sync Sources ---
    public static final String SYNC_SOURCE_NONE = "NONE";
    public static final String SYNC_SOURCE_BUNDLED_SEED = "BUNDLED_SEED";
    public static final String SYNC_SOURCE_REMOTE_HTTPS = "REMOTE_HTTPS";

    // --- Bundled Assets ---
    public static final String ASSET_PROGRAMME_SEED = "programme_seed.json";
    public static final String ASSET_GUIDE_VENUE = "guides/venue_guide.html";
    public static final String ASSET_GUIDE_ACCESSIBILITY = "guides/accessibility_guide.html";

    // --- WebViewAssetLoader ---
    public static final String APP_ASSETS_HOST = "appassets.androidplatform.net";
    public static final String APP_ASSETS_BASE_URL = "https://" + APP_ASSETS_HOST + "/assets/";

    // --- Networking ---
    /** Populate once the assignment HTTPS feed URL is confirmed. */
    public static final String REMOTE_PROGRAMME_URL = "";
    public static final int HTTP_CONNECT_TIMEOUT_MS = 10_000;
    public static final int HTTP_READ_TIMEOUT_MS = 15_000;
    public static final int MAX_PROGRAMME_PAYLOAD_BYTES = 2 * 1024 * 1024; // 2 MB

    // --- Intent Extras ---
    public static final String EXTRA_FILTER_MODE = "com.kilnstead.makersweek.EXTRA_FILTER_MODE";
    public static final String EXTRA_DAY = "com.kilnstead.makersweek.EXTRA_DAY";
    public static final String EXTRA_VENUE_ID = "com.kilnstead.makersweek.EXTRA_VENUE_ID";
    public static final String EXTRA_SESSION_ID = "com.kilnstead.makersweek.EXTRA_SESSION_ID";
    public static final String EXTRA_OPEN_NOTE = "com.kilnstead.makersweek.EXTRA_OPEN_NOTE";
    public static final String EXTRA_GUIDE_ASSET = "com.kilnstead.makersweek.EXTRA_GUIDE_ASSET";
    public static final String EXTRA_GUIDE_ANCHOR = "com.kilnstead.makersweek.EXTRA_GUIDE_ANCHOR";
    public static final String EXTRA_GUIDE_TITLE = "com.kilnstead.makersweek.EXTRA_GUIDE_TITLE";

    // --- Programme Filter Modes ---
    public static final String FILTER_MODE_ALL = "ALL";
    public static final String FILTER_MODE_SAVED = "SAVED";
    public static final String FILTER_MODE_VENUE = "VENUE";

    // --- Session Status Values ---
    public static final String SESSION_STATUS_SCHEDULED = "SCHEDULED";
    public static final String SESSION_STATUS_CANCELLED = "CANCELLED";
    public static final String SESSION_STATUS_RESCHEDULED = "RESCHEDULED";

    // --- Passport Stamp Methods ---
    public static final String STAMP_METHOD_CODE_VERIFIED = "CODE_VERIFIED";

    // --- Stamp Verification Rate Limiting ---
    public static final int STAMP_MAX_FAILED_ATTEMPTS = 5;
    public static final long STAMP_COOLDOWN_MS = 5_000L;
}

