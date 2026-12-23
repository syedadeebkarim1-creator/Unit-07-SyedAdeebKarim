package com.kilnstead.lifecyclelogger;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;

/**
 * Standalone P2 – Lifecycle Logger Activity.
 *
 * <p>Logs all seven Activity lifecycle callbacks ({@code onCreate}, {@code onStart},
 * {@code onResume}, {@code onPause}, {@code onStop}, {@code onRestart}, {@code onDestroy})
 * to Logcat under tag {@link #LOG_TAG} and displays them in a scrollable on-screen log.
 * Preserves both the counter and log entries across configuration changes via
 * {@link #onSaveInstanceState(Bundle)}.</p>
 *
 * <p>Note: Moving the app to the background typically calls {@code onPause} and {@code onStop},
 * not necessarily {@code onDestroy}.</p>
 */
public class MainActivity extends AppCompatActivity {

    public static final String LOG_TAG = "KMW_Lifecycle";

    private static final String STATE_COUNTER = "state_counter";
    private static final String STATE_LOG_ENTRIES = "state_log_entries";
    private static final String STATE_SEQUENCE = "state_sequence";

    private int counter = 0;
    private int sequence = 1;
    private ArrayList<String> logEntries = new ArrayList<>();

    private TextView tvCounter;
    private TextView tvLifecycleLog;
    private ScrollView scrollLog;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        applyInsets(findViewById(R.id.mainRoot));

        tvCounter = findViewById(R.id.tvCounter);
        tvLifecycleLog = findViewById(R.id.tvLifecycleLog);
        scrollLog = findViewById(R.id.scrollLog);

        boolean restored = savedInstanceState != null;
        if (restored) {
            counter = savedInstanceState.getInt(STATE_COUNTER, 0);
            sequence = savedInstanceState.getInt(STATE_SEQUENCE, 1);
            ArrayList<String> savedEntries = savedInstanceState.getStringArrayList(STATE_LOG_ENTRIES);
            if (savedEntries != null) {
                logEntries = new ArrayList<>(savedEntries);
            }
        }

        findViewById(R.id.btnIncrement).setOnClickListener(v -> {
            counter++;
            updateCounterUi();
            logEvent("counter++", "counter=" + counter);
        });

        findViewById(R.id.btnReset).setOnClickListener(v -> {
            counter = 0;
            updateCounterUi();
            logEvent("counterReset", "counter=0");
        });

        findViewById(R.id.btnClearLog).setOnClickListener(v -> {
            logEntries.clear();
            updateLogUi();
        });

        updateCounterUi();
        logEvent("onCreate", "savedState=" + restored + ", counter=" + counter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        logEvent("onStart", "counter=" + counter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        logEvent("onResume", "counter=" + counter);
    }

    @Override
    protected void onPause() {
        logEvent("onPause", "counter=" + counter);
        super.onPause();
    }

    @Override
    protected void onStop() {
        logEvent("onStop", "counter=" + counter);
        super.onStop();
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        logEvent("onRestart", "counter=" + counter);
    }

    @Override
    protected void onDestroy() {
        logEvent("onDestroy", "isFinishing=" + isFinishing() + ", counter=" + counter);
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        logEvent("onSaveInstanceState", "counter=" + counter);
        outState.putInt(STATE_COUNTER, counter);
        outState.putInt(STATE_SEQUENCE, sequence);
        outState.putStringArrayList(STATE_LOG_ENTRIES, new ArrayList<>(logEntries));
        super.onSaveInstanceState(outState);
    }

    private void logEvent(String callback, String detail) {
        String entry = LifecycleLogHelper.formatEntry(
                sequence++,
                System.currentTimeMillis(),
                callback,
                detail
        );
        Log.d(LOG_TAG, entry);
        LifecycleLogHelper.appendBounded(logEntries, entry, LifecycleLogHelper.MAX_LOG_ENTRIES);
        if (tvLifecycleLog != null) {
            updateLogUi();
        }
    }

    private void updateCounterUi() {
        if (tvCounter != null) {
            tvCounter.setText(String.valueOf(counter));
        }
    }

    private void updateLogUi() {
        if (logEntries.isEmpty()) {
            tvLifecycleLog.setText(R.string.log_empty);
            return;
        }
        tvLifecycleLog.setText(LifecycleLogHelper.joinEntries(logEntries));
        if (scrollLog != null) {
            scrollLog.post(() -> scrollLog.fullScroll(View.FOCUS_DOWN));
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

