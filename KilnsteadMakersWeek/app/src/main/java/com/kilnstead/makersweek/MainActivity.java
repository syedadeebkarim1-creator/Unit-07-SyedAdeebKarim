package com.kilnstead.makersweek;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;
import com.kilnstead.makersweek.activities.AboutActivity;
import com.kilnstead.makersweek.activities.BaseAppActivity;
import com.kilnstead.makersweek.activities.PassportActivity;
import com.kilnstead.makersweek.activities.ProgrammeActivity;
import com.kilnstead.makersweek.activities.SettingsSyncActivity;
import com.kilnstead.makersweek.activities.VenuesActivity;
import com.kilnstead.makersweek.database.PassportRepository;
import com.kilnstead.makersweek.database.ProgrammeRepository;
import com.kilnstead.makersweek.models.SyncResult;
import com.kilnstead.makersweek.utils.AppExecutors;
import com.kilnstead.makersweek.utils.Constants;

/**
 * Launcher Home Hub for Kilnstead Makers Week.
 * Triggers offline seed import on first run and displays summary stats and navigation cards.
 */
public class MainActivity extends BaseAppActivity {

    private ProgrammeRepository programmeRepository;
    private PassportRepository passportRepository;

    private ProgressBar progressHomeSync;
    private TextView tvSyncStatus;
    private MaterialCardView cardHomeError;
    private TextView tvHomeError;
    private TextView tvPassportCount;
    private ProgressBar progressPassport;
    private TextView tvSavedCount;
    private TextView tvStatsSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        applyStandardWindowInsets();

        programmeRepository = new ProgrammeRepository(this);
        passportRepository = new PassportRepository(this);

        progressHomeSync = findViewById(R.id.progressHomeSync);
        tvSyncStatus = findViewById(R.id.tvSyncStatus);
        cardHomeError = findViewById(R.id.cardHomeError);
        tvHomeError = findViewById(R.id.tvHomeError);
        tvPassportCount = findViewById(R.id.tvPassportCount);
        progressPassport = findViewById(R.id.progressPassport);
        tvSavedCount = findViewById(R.id.tvSavedCount);
        tvStatsSummary = findViewById(R.id.tvStatsSummary);

        findViewById(R.id.btnHomeRetry).setOnClickListener(v -> ensureSeededAndRefresh());

        findViewById(R.id.cardNavProgramme).setOnClickListener(v -> {
            Intent intent = new Intent(this, ProgrammeActivity.class);
            intent.putExtra(Constants.EXTRA_FILTER_MODE, Constants.FILTER_MODE_ALL);
            startActivity(intent);
        });

        findViewById(R.id.cardNavSaved).setOnClickListener(v -> {
            Intent intent = new Intent(this, ProgrammeActivity.class);
            intent.putExtra(Constants.EXTRA_FILTER_MODE, Constants.FILTER_MODE_SAVED);
            startActivity(intent);
        });

        findViewById(R.id.cardNavVenues).setOnClickListener(v ->
                startActivity(new Intent(this, VenuesActivity.class))
        );

        findViewById(R.id.cardNavPassport).setOnClickListener(v ->
                startActivity(new Intent(this, PassportActivity.class))
        );

        findViewById(R.id.cardNavSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsSyncActivity.class))
        );

        findViewById(R.id.cardNavAbout).setOnClickListener(v ->
                startActivity(new Intent(this, AboutActivity.class))
        );

        ensureSeededAndRefresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefsManager.isSeedLoaded()) {
            refreshSummaryStats();
        }
    }

    private void ensureSeededAndRefresh() {
        progressHomeSync.setVisibility(View.VISIBLE);
        cardHomeError.setVisibility(View.GONE);
        tvSyncStatus.setText(R.string.home_sync_loading);

        AppExecutors.runOnDbThread(() -> {
            try {
                SyncResult seedResult = programmeRepository.seedFromAssetsIfNeeded(
                        getApplicationContext(),
                        prefsManager,
                        System.currentTimeMillis()
                );
                int venues = programmeRepository.countActiveVenues();
                int sessions = programmeRepository.countActiveSessions();
                int stamped = passportRepository.getStampedCount();
                int saved = passportRepository.getBookmarkedCount();
                int goal = prefsManager.getPassportGoal();
                String source = prefsManager.getSyncSource();
                String version = prefsManager.getProgrammeVersion();

                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    progressHomeSync.setVisibility(View.GONE);
                    if (seedResult.getStatus() == SyncResult.Status.FAILED) {
                        cardHomeError.setVisibility(View.VISIBLE);
                        tvHomeError.setText(seedResult.getMessage());
                        tvSyncStatus.setText(R.string.home_sync_ready_none);
                    } else {
                        cardHomeError.setVisibility(View.GONE);
                        updateSyncLabel(source, version);
                    }
                    bindStats(venues, sessions, stamped, saved, goal);
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    progressHomeSync.setVisibility(View.GONE);
                    cardHomeError.setVisibility(View.VISIBLE);
                    tvHomeError.setText(R.string.error_generic_load);
                    tvSyncStatus.setText(R.string.home_sync_ready_none);
                });
            }
        });
    }

    private void refreshSummaryStats() {
        AppExecutors.runOnDbThread(() -> {
            try {
                int venues = programmeRepository.countActiveVenues();
                int sessions = programmeRepository.countActiveSessions();
                int stamped = passportRepository.getStampedCount();
                int saved = passportRepository.getBookmarkedCount();
                int goal = prefsManager.getPassportGoal();
                String source = prefsManager.getSyncSource();
                String version = prefsManager.getProgrammeVersion();

                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    updateSyncLabel(source, version);
                    bindStats(venues, sessions, stamped, saved, goal);
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    cardHomeError.setVisibility(View.VISIBLE);
                    tvHomeError.setText(R.string.error_generic_load);
                });
            }
        });
    }

    private void updateSyncLabel(String source, String version) {
        String safeVersion = version.isEmpty() ? "—" : version;
        if (Constants.SYNC_SOURCE_REMOTE_HTTPS.equals(source)) {
            tvSyncStatus.setText(getString(R.string.home_sync_ready_remote, safeVersion));
        } else if (Constants.SYNC_SOURCE_BUNDLED_SEED.equals(source)) {
            tvSyncStatus.setText(getString(R.string.home_sync_ready_seed, safeVersion));
        } else {
            tvSyncStatus.setText(R.string.home_sync_ready_none);
        }
    }

    private void bindStats(int venues, int sessions, int stamped, int saved, int goal) {
        int safeGoal = Math.max(1, goal);
        tvPassportCount.setText(getString(R.string.home_passport_count, stamped, safeGoal));
        progressPassport.setMax(safeGoal);
        progressPassport.setProgress(Math.min(stamped, safeGoal));
        tvSavedCount.setText(getString(R.string.home_saved_count, saved));
        tvStatsSummary.setText(getString(R.string.home_stats_summary, sessions, venues));
    }
}
