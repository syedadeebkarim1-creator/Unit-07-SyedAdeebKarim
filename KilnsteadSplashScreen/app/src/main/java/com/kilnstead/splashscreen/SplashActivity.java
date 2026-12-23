package com.kilnstead.splashscreen;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Branded splash screen for the standalone P4 – Splash Screen practice app.
 *
 * <p>Uses a lifecycle-safe {@link Handler} with remaining-time tracking across configuration
 * changes, prevents duplicate navigation, and calls {@link #finish()} so pressing Back from
 * {@link MainActivity} never returns here.</p>
 */
public class SplashActivity extends AppCompatActivity {

    public static final long SPLASH_DURATION_MS = 2_000L;

    private static final String STATE_START_ELAPSED_MS = "state_splash_start_elapsed_ms";
    private static final String STATE_HAS_NAVIGATED = "state_splash_has_navigated";

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable navigateRunnable = this::navigateToMainIfNeeded;

    private long splashStartElapsedMs;
    private boolean hasNavigated = false;
    private View contentGroup;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_splash);
        applyInsets(findViewById(R.id.splashRoot));

        if (savedInstanceState != null) {
            splashStartElapsedMs = savedInstanceState.getLong(
                    STATE_START_ELAPSED_MS,
                    SystemClock.elapsedRealtime()
            );
            hasNavigated = savedInstanceState.getBoolean(STATE_HAS_NAVIGATED, false);
        } else {
            splashStartElapsedMs = SystemClock.elapsedRealtime();
        }

        contentGroup = findViewById(R.id.splashContentGroup);
        if (savedInstanceState == null && contentGroup != null) {
            contentGroup.setAlpha(0f);
            contentGroup.animate()
                    .alpha(1f)
                    .setDuration(350L)
                    .start();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hasNavigated) {
            return;
        }
        long remainingMs = computeRemainingDelayMs(
                splashStartElapsedMs,
                SystemClock.elapsedRealtime(),
                SPLASH_DURATION_MS
        );
        mainHandler.removeCallbacks(navigateRunnable);
        if (remainingMs <= 0L) {
            navigateToMainIfNeeded();
        } else {
            mainHandler.postDelayed(navigateRunnable, remainingMs);
        }
    }

    @Override
    protected void onPause() {
        mainHandler.removeCallbacks(navigateRunnable);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacks(navigateRunnable);
        if (contentGroup != null) {
            contentGroup.animate().cancel();
        }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_START_ELAPSED_MS, splashStartElapsedMs);
        outState.putBoolean(STATE_HAS_NAVIGATED, hasNavigated);
    }

    /**
     * Pure helper computing remaining splash delay in milliseconds (never negative).
     */
    public static long computeRemainingDelayMs(
            long startElapsedMs,
            long nowElapsedMs,
            long durationMs
    ) {
        long elapsed = Math.max(0L, nowElapsedMs - startElapsedMs);
        return Math.max(0L, durationMs - elapsed);
    }

    private void navigateToMainIfNeeded() {
        if (hasNavigated || isFinishing() || isDestroyed()) {
            return;
        }
        hasNavigated = true;
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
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

