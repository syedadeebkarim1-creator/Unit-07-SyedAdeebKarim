package com.kilnstead.makersweek.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Typed wrapper around {@link SharedPreferences} for small application settings,
 * sync metadata, and visitor profile preferences.
 *
 * <p>Programme records and passport stamps belong in SQLite, never in SharedPreferences.</p>
 */
public class PrefsManager {

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this(context.getApplicationContext().getSharedPreferences(
                Constants.PREFS_NAME,
                Context.MODE_PRIVATE
        ));
    }

    /**
     * Alternate constructor allowing tests to supply an isolated SharedPreferences instance.
     */
    public PrefsManager(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public boolean isSeedLoaded() {
        return prefs.getBoolean(Constants.PREF_SEED_LOADED, false);
    }

    public void setSeedLoaded(boolean loaded) {
        prefs.edit().putBoolean(Constants.PREF_SEED_LOADED, loaded).apply();
    }

    public int getSeedVersion() {
        return prefs.getInt(Constants.PREF_SEED_VERSION, 0);
    }

    public void setSeedVersion(int version) {
        prefs.edit().putInt(Constants.PREF_SEED_VERSION, version).apply();
    }

    public String getProgrammeVersion() {
        return prefs.getString(Constants.PREF_PROGRAMME_VERSION, "");
    }

    public void setProgrammeVersion(String version) {
        prefs.edit().putString(Constants.PREF_PROGRAMME_VERSION, version != null ? version : "").apply();
    }

    public long getLastSyncUtc() {
        return prefs.getLong(Constants.PREF_LAST_SYNC_UTC, 0L);
    }

    public void setLastSyncUtc(long utcMillis) {
        prefs.edit().putLong(Constants.PREF_LAST_SYNC_UTC, utcMillis).apply();
    }

    public String getSyncSource() {
        return prefs.getString(Constants.PREF_SYNC_SOURCE, Constants.SYNC_SOURCE_NONE);
    }

    public void setSyncSource(String source) {
        String safe = (source != null && !source.isEmpty()) ? source : Constants.SYNC_SOURCE_NONE;
        prefs.edit().putString(Constants.PREF_SYNC_SOURCE, safe).apply();
    }

    public String getHttpEtag() {
        return prefs.getString(Constants.PREF_HTTP_ETAG, "");
    }

    public void setHttpEtag(String etag) {
        prefs.edit().putString(Constants.PREF_HTTP_ETAG, etag != null ? etag : "").apply();
    }

    public String getHttpLastModified() {
        return prefs.getString(Constants.PREF_HTTP_LAST_MODIFIED, "");
    }

    public void setHttpLastModified(String lastModified) {
        prefs.edit().putString(
                Constants.PREF_HTTP_LAST_MODIFIED,
                lastModified != null ? lastModified : ""
        ).apply();
    }

    public boolean isWifiOnlySync() {
        return prefs.getBoolean(Constants.PREF_WIFI_ONLY_SYNC, false);
    }

    public void setWifiOnlySync(boolean wifiOnly) {
        prefs.edit().putBoolean(Constants.PREF_WIFI_ONLY_SYNC, wifiOnly).apply();
    }

    public String getVisitorName() {
        return prefs.getString(Constants.PREF_VISITOR_NAME, "");
    }

    public void setVisitorName(String name) {
        prefs.edit().putString(Constants.PREF_VISITOR_NAME, name != null ? name.trim() : "").apply();
    }

    public String getVisitorEmail() {
        return prefs.getString(Constants.PREF_VISITOR_EMAIL, "");
    }

    public void setVisitorEmail(String email) {
        prefs.edit().putString(Constants.PREF_VISITOR_EMAIL, email != null ? email.trim() : "").apply();
    }

    public int getThemeMode() {
        return prefs.getInt(Constants.PREF_THEME_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt(Constants.PREF_THEME_MODE, mode).apply();
    }

    public boolean isShowCancelled() {
        return prefs.getBoolean(Constants.PREF_SHOW_CANCELLED, true);
    }

    public void setShowCancelled(boolean show) {
        prefs.edit().putBoolean(Constants.PREF_SHOW_CANCELLED, show).apply();
    }

    public int getPassportGoal() {
        return prefs.getInt(Constants.PREF_PASSPORT_GOAL, Constants.DEFAULT_PASSPORT_GOAL);
    }

    public void setPassportGoal(int goal) {
        int safeGoal = Math.max(1, goal);
        prefs.edit().putInt(Constants.PREF_PASSPORT_GOAL, safeGoal).apply();
    }

    /**
     * Clears HTTP conditional-fetch headers (ETag / Last-Modified) to force a full refresh
     * on the next HTTPS sync without touching visitor preferences or SQLite data.
     */
    public void clearSyncCache() {
        prefs.edit()
                .remove(Constants.PREF_HTTP_ETAG)
                .remove(Constants.PREF_HTTP_LAST_MODIFIED)
                .apply();
    }

    /**
     * Updates sync metadata atomically after a seed or remote programme transaction commits.
     */
    public void recordProgrammeApplied(
            String programmeVersion,
            String syncSource,
            long timestampUtc,
            boolean markSeedLoaded
    ) {
        SharedPreferences.Editor editor = prefs.edit()
                .putString(Constants.PREF_PROGRAMME_VERSION, programmeVersion != null ? programmeVersion : "")
                .putString(Constants.PREF_SYNC_SOURCE, syncSource != null ? syncSource : Constants.SYNC_SOURCE_NONE)
                .putLong(Constants.PREF_LAST_SYNC_UTC, timestampUtc);
        if (markSeedLoaded) {
            editor.putBoolean(Constants.PREF_SEED_LOADED, true);
        }
        editor.apply();
    }
}

