package com.kilnstead.makersweek.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.utils.PrefsManager;

/**
 * Shared base Activity providing consistent edge-to-edge system bar + IME inset handling,
 * theme application, toolbar navigation setup, and learner ID footer binding across all screens.
 */
public abstract class BaseAppActivity extends AppCompatActivity {

    protected PrefsManager prefsManager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        prefsManager = new PrefsManager(this);
        applySavedThemeMode();
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
    }

    protected void applySavedThemeMode() {
        int desiredMode = prefsManager.getThemeMode();
        if (AppCompatDelegate.getDefaultNightMode() != desiredMode) {
            AppCompatDelegate.setDefaultNightMode(desiredMode);
        }
    }

    /**
     * Applies combined system-bar and soft-keyboard (IME) insets to the root view ({@code R.id.main})
     * and ensures the shared learner ID footer displays {@code @string/learner_id}.
     */
    protected void applyStandardWindowInsets() {
        View root = findViewById(R.id.main);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(
                        WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime()
                );
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }
        TextView footerText = findViewById(R.id.tvLearnerId);
        if (footerText != null) {
            footerText.setText(R.string.learner_id);
        }
    }

    /**
     * Configures the screen toolbar with title and optional back/up arrow navigation.
     */
    protected void setupToolbar(int toolbarId, int titleResId, boolean showBackButton) {
        Toolbar toolbar = findViewById(toolbarId);
        if (toolbar == null) {
            return;
        }
        toolbar.setTitle(titleResId);
        setSupportActionBar(toolbar);
        if (showBackButton && getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            toolbar.setNavigationContentDescription(R.string.action_back);
            toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        }
    }

    /**
     * Safely checks whether this Activity is still alive to receive asynchronous UI updates.
     */
    protected boolean isUiActive() {
        return !isFinishing() && !isDestroyed();
    }
}

