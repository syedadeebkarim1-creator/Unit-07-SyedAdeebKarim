package com.kilnstead.makersweek.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import com.kilnstead.makersweek.database.ProgrammeRepository;
import com.kilnstead.makersweek.models.SyncResult;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.net.ssl.HttpsURLConnection;

/**
 * Application-scoped HTTPS programme synchronization manager.
 *
 * <p>Uses {@link HttpsURLConnection} with strict {@code https://} enforcement, no cleartext
 * redirects, conditional {@code ETag}/{@code Last-Modified} headers, a streaming payload size
 * cap, full in-memory validation via {@link ProgrammeJsonParser}, and atomic transactional
 * application through {@link ProgrammeRepository} so visitor bookmarks, stamps, and notes
 * are never lost.</p>
 */
public class ProgrammeSyncManager {

    public interface SyncListener {
        void onSyncStarted();

        void onSyncFinished(SyncResult result);
    }

    public static final class PayloadTooLargeException extends IOException {
        public PayloadTooLargeException(String message) {
            super(message);
        }
    }

    private static volatile ProgrammeSyncManager instance;

    private final Context appContext;
    private final ProgrammeRepository programmeRepository;
    private final PrefsManager prefsManager;
    private final AtomicBoolean syncInProgress = new AtomicBoolean(false);
    private volatile SyncListener listener;

    public static ProgrammeSyncManager getInstance(Context context) {
        if (instance == null) {
            synchronized (ProgrammeSyncManager.class) {
                if (instance == null) {
                    instance = new ProgrammeSyncManager(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private ProgrammeSyncManager(Context appContext) {
        this.appContext = appContext;
        this.programmeRepository = new ProgrammeRepository(appContext);
        this.prefsManager = new PrefsManager(appContext);
    }

    public void setListener(SyncListener listener) {
        this.listener = listener;
    }

    public void clearListener(SyncListener listener) {
        if (this.listener == listener) {
            this.listener = null;
        }
    }

    public boolean isSyncInProgress() {
        return syncInProgress.get();
    }

    /**
     * Starts an asynchronous HTTPS sync against {@code endpointUrl}.
     * Safe to invoke from the main thread; all network and database work runs on the DB executor.
     */
    public void startSync(String endpointUrl) {
        if (!syncInProgress.compareAndSet(false, true)) {
            return;
        }
        notifyStarted();

        AppExecutors.runOnDbThread(() -> {
            SyncResult result;
            try {
                result = performSyncBlocking(endpointUrl, System.currentTimeMillis());
            } catch (RuntimeException e) {
                result = SyncResult.failed("Unexpected error during programme sync.");
            } finally {
                syncInProgress.set(false);
            }
            notifyFinished(result);
        });
    }

    /**
     * Validates that an endpoint URL is non-blank, syntactically valid, and strictly uses HTTPS.
     *
     * @return parsed {@link URL} or {@code null} if invalid / non-HTTPS
     */
    public static URL validateHttpsUrl(String urlString) {
        if (urlString == null) {
            return null;
        }
        String trimmed = urlString.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            URL url = new URL(trimmed);
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                return null;
            }
            if (url.getHost() == null || url.getHost().trim().isEmpty()) {
                return null;
            }
            return url;
        } catch (MalformedURLException e) {
            return null;
        }
    }

    /**
     * Reads UTF-8 text from {@code inputStream} while enforcing a strict maximum byte count
     * to guard against oversized responses causing out-of-memory errors.
     */
    public static String readLimitedUtf8(InputStream inputStream, int maxBytes) throws IOException {
        if (inputStream == null) {
            throw new IOException("Response stream is empty.");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int totalRead = 0;
        int read;
        while ((read = inputStream.read(buffer)) != -1) {
            totalRead += read;
            if (totalRead > maxBytes) {
                throw new PayloadTooLargeException(
                        "Programme feed exceeds maximum allowed size of " + maxBytes + " bytes."
                );
            }
            out.write(buffer, 0, read);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private SyncResult performSyncBlocking(String endpointUrl, long nowUtc) {
        if (endpointUrl == null || endpointUrl.trim().isEmpty()) {
            return SyncResult.offlineSkipped(
                    "No remote HTTPS feed URL is configured yet. Offline programme data remains active."
            );
        }

        URL url = validateHttpsUrl(endpointUrl);
        if (url == null) {
            return SyncResult.failed("Invalid sync URL. Only secure https:// endpoints are permitted.");
        }

        // Connectivity and Wi-Fi-only checks (API 23+ NetworkCapabilities).
        ConnectivityManager cm = (ConnectivityManager) appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return SyncResult.offlineSkipped("Network service unavailable. Keeping offline programme.");
        }
        Network activeNetwork = cm.getActiveNetwork();
        NetworkCapabilities caps = activeNetwork != null ? cm.getNetworkCapabilities(activeNetwork) : null;
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return SyncResult.offlineSkipped("You appear to be offline. Keeping saved offline programme.");
        }
        if (prefsManager.isWifiOnlySync() && !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return SyncResult.offlineSkipped("Wi-Fi-only sync is enabled. Connect to Wi-Fi to check for updates.");
        }

        HttpsURLConnection connection = null;
        try {
            connection = (HttpsURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/json");
            connection.setConnectTimeout(Constants.HTTP_CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(Constants.HTTP_READ_TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);

            String etag = prefsManager.getHttpEtag();
            if (!etag.isEmpty()) {
                connection.setRequestProperty("If-None-Match", etag);
            }
            String lastModified = prefsManager.getHttpLastModified();
            if (!lastModified.isEmpty()) {
                connection.setRequestProperty("If-Modified-Since", lastModified);
            }

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_NOT_MODIFIED) {
                prefsManager.setLastSyncUtc(nowUtc);
                return SyncResult.notModified(
                        prefsManager.getProgrammeVersion(),
                        "Programme is already up to date (HTTP 304)."
                );
            }

            if (responseCode != HttpURLConnection.HTTP_OK) {
                return SyncResult.failed(
                        "Unable to download programme update (HTTP " + responseCode + "). Existing data kept."
                );
            }

            int declaredLength = connection.getContentLength();
            if (declaredLength > Constants.MAX_PROGRAMME_PAYLOAD_BYTES) {
                return SyncResult.failed(
                        "Programme update rejected: response exceeds 2 MB safety limit."
                );
            }

            String jsonBody;
            try (InputStream is = connection.getInputStream()) {
                jsonBody = readLimitedUtf8(is, Constants.MAX_PROGRAMME_PAYLOAD_BYTES);
            }

            ProgrammeJsonParser.ParsedProgramme parsed = ProgrammeJsonParser.parse(jsonBody, nowUtc);
            SyncResult applied = programmeRepository.applyProgramme(parsed);
            if (applied.isSuccess()) {
                prefsManager.recordProgrammeApplied(
                        parsed.getProgrammeVersion(),
                        Constants.SYNC_SOURCE_REMOTE_HTTPS,
                        nowUtc,
                        false
                );
                String newEtag = connection.getHeaderField("ETag");
                if (newEtag != null) {
                    prefsManager.setHttpEtag(newEtag.trim());
                }
                String newLastModified = connection.getHeaderField("Last-Modified");
                if (newLastModified != null) {
                    prefsManager.setHttpLastModified(newLastModified.trim());
                }
            }
            return applied;
        } catch (PayloadTooLargeException e) {
            return SyncResult.failed("Programme update rejected: response exceeds 2 MB safety limit.");
        } catch (ProgrammeJsonParser.ProgrammeParseException e) {
            return SyncResult.failed("Programme update rejected: invalid JSON feed (" + e.getMessage() + ").");
        } catch (IOException e) {
            return SyncResult.failed("Network error while checking for updates. Existing offline data kept.");
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void notifyStarted() {
        SyncListener current = listener;
        if (current != null) {
            AppExecutors.runOnMainThread(current::onSyncStarted);
        }
    }

    private void notifyFinished(SyncResult result) {
        SyncListener current = listener;
        if (current != null) {
            AppExecutors.runOnMainThread(() -> current.onSyncFinished(result));
        }
    }
}

