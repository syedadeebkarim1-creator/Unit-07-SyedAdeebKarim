package com.kilnstead.jsonreader;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Standalone P3 – JSON Reader Activity.
 *
 * <p>Reads {@code assets/programme_update.json} and parses it off the main thread using
 * {@link ExecutorService} and built-in {@code org.json}, posting results and error states
 * back to the UI thread via a main-thread {@link Handler}.</p>
 */
public class MainActivity extends AppCompatActivity {

    public static final String ASSET_PROGRAMME_UPDATE = "programme_update.json";
    private static final String SAMPLE_INVALID_JSON =
            "{\"festival\":\"Broken Sample\",\"version\":\"bad\",\"sessions\":[{\"id\":\"X1\"}]}";

    private final ExecutorService jsonExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "p3-json-worker");
        thread.setDaemon(true);
        return thread;
    });
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private SessionListAdapter adapter;
    private Button btnLoadValid;
    private Button btnTestInvalid;
    private View cardMetadata;
    private TextView tvMetaFestival;
    private TextView tvMetaVersion;
    private TextView tvMetaUpdated;
    private TextView tvMetaCount;
    private ListView listSessions;
    private View layoutLoading;
    private View layoutError;
    private TextView tvErrorMessage;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        applyInsets(findViewById(R.id.mainRoot));

        btnLoadValid = findViewById(R.id.btnLoadValid);
        btnTestInvalid = findViewById(R.id.btnTestInvalid);
        cardMetadata = findViewById(R.id.cardMetadata);
        tvMetaFestival = findViewById(R.id.tvMetaFestival);
        tvMetaVersion = findViewById(R.id.tvMetaVersion);
        tvMetaUpdated = findViewById(R.id.tvMetaUpdated);
        tvMetaCount = findViewById(R.id.tvMetaCount);
        listSessions = findViewById(R.id.listSessions);
        layoutLoading = findViewById(R.id.layoutLoading);
        layoutError = findViewById(R.id.layoutError);
        tvErrorMessage = findViewById(R.id.tvErrorMessage);

        adapter = new SessionListAdapter(this);
        listSessions.setAdapter(adapter);

        btnLoadValid.setOnClickListener(v -> loadFromAsset());
        btnTestInvalid.setOnClickListener(v -> parseJsonAsync(SAMPLE_INVALID_JSON));
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadFromAsset());

        loadFromAsset();
    }

    @Override
    protected void onDestroy() {
        jsonExecutor.shutdownNow();
        super.onDestroy();
    }

    private void loadFromAsset() {
        setLoadingState(true);
        jsonExecutor.execute(() -> {
            try {
                String json = readAssetUtf8(ASSET_PROGRAMME_UPDATE);
                ProgrammeUpdate parsed = ProgrammeJsonParser.parse(json);
                postSuccess(parsed);
            } catch (IOException e) {
                postError("Could not read asset '" + ASSET_PROGRAMME_UPDATE + "': " + e.getMessage());
            } catch (ProgrammeJsonParser.ProgrammeParseException e) {
                postError(e.getMessage());
            } catch (RuntimeException e) {
                postError("Unexpected error while reading programme JSON.");
            }
        });
    }

    private void parseJsonAsync(String rawJson) {
        setLoadingState(true);
        jsonExecutor.execute(() -> {
            try {
                ProgrammeUpdate parsed = ProgrammeJsonParser.parse(rawJson);
                postSuccess(parsed);
            } catch (ProgrammeJsonParser.ProgrammeParseException e) {
                postError(e.getMessage());
            } catch (RuntimeException e) {
                postError("Unexpected error while parsing JSON.");
            }
        });
    }

    private void postSuccess(ProgrammeUpdate update) {
        mainHandler.post(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            setLoadingState(false);
            layoutError.setVisibility(View.GONE);
            cardMetadata.setVisibility(View.VISIBLE);
            listSessions.setVisibility(View.VISIBLE);

            tvMetaFestival.setText(update.getFestival());
            tvMetaVersion.setText(getString(R.string.meta_version, update.getVersion()));
            tvMetaUpdated.setText(getString(R.string.meta_updated, update.getUpdated()));
            tvMetaCount.setText(getString(R.string.meta_sessions_count, update.getSessions().size()));

            adapter.submitList(update.getSessions());
        });
    }

    private void postError(String message) {
        mainHandler.post(() -> {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            setLoadingState(false);
            cardMetadata.setVisibility(View.GONE);
            listSessions.setVisibility(View.GONE);
            layoutError.setVisibility(View.VISIBLE);
            tvErrorMessage.setText(message != null ? message : getString(R.string.error_heading));
        });
    }

    private void setLoadingState(boolean loading) {
        btnLoadValid.setEnabled(!loading);
        btnTestInvalid.setEnabled(!loading);
        layoutLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading) {
            layoutError.setVisibility(View.GONE);
            listSessions.setVisibility(View.GONE);
        }
    }

    private String readAssetUtf8(String assetPath) throws IOException {
        try (InputStream is = getAssets().open(assetPath);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = is.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private void applyInsets(View root) {
        if (root == null) {
            return;
        }
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }
}
