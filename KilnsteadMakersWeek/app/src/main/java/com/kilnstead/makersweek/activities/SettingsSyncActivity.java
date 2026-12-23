package com.kilnstead.makersweek.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.models.SyncResult;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.DateTimeUtils;
import com.kilnstead.makersweek.utils.ProgrammeSyncManager;

/**
 * Manages visitor profile details (name, email, passport goal), theme selection,
 * Wi-Fi-only preference, and manual HTTPS programme synchronization controls.
 */
public class SettingsSyncActivity extends BaseAppActivity implements ProgrammeSyncManager.SyncListener {

    private ProgrammeSyncManager syncManager;

    private EditText etVisitorName;
    private EditText etVisitorEmail;
    private EditText etPassportGoal;
    private RadioGroup rgThemeMode;
    private SwitchMaterial switchWifiOnly;
    private TextView tvSyncSource;
    private TextView tvSyncVersion;
    private TextView tvSyncLastChecked;
    private TextView tvEndpointStatus;
    private View layoutSyncProgress;
    private TextView tvSyncResultMessage;
    private Button btnCheckUpdates;

    private boolean suppressThemeCallback = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_sync);
        applyStandardWindowInsets();
        setupToolbar(R.id.toolbar, R.string.title_settings_sync, true);

        syncManager = ProgrammeSyncManager.getInstance(this);
        bindViews();
        loadPreferencesIntoUi();
        refreshSyncMetadata();
    }

    @Override
    protected void onStart() {
        super.onStart();
        syncManager.setListener(this);
        updateSyncProgressUi(syncManager.isSyncInProgress());
    }

    @Override
    protected void onStop() {
        syncManager.clearListener(this);
        super.onStop();
    }

    private void bindViews() {
        etVisitorName = findViewById(R.id.etVisitorName);
        etVisitorEmail = findViewById(R.id.etVisitorEmail);
        etPassportGoal = findViewById(R.id.etPassportGoal);
        rgThemeMode = findViewById(R.id.rgThemeMode);
        switchWifiOnly = findViewById(R.id.switchWifiOnly);
        tvSyncSource = findViewById(R.id.tvSyncSource);
        tvSyncVersion = findViewById(R.id.tvSyncVersion);
        tvSyncLastChecked = findViewById(R.id.tvSyncLastChecked);
        tvEndpointStatus = findViewById(R.id.tvEndpointStatus);
        layoutSyncProgress = findViewById(R.id.layoutSyncProgress);
        tvSyncResultMessage = findViewById(R.id.tvSyncResultMessage);
        btnCheckUpdates = findViewById(R.id.btnCheckUpdates);

        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> saveProfile());
        btnCheckUpdates.setOnClickListener(v -> {
            tvSyncResultMessage.setVisibility(View.GONE);
            syncManager.startSync(Constants.REMOTE_PROGRAMME_URL);
        });
        findViewById(R.id.btnClearSyncCache).setOnClickListener(v -> {
            prefsManager.clearSyncCache();
            showSnackbar(R.string.msg_sync_cache_cleared);
        });
        findViewById(R.id.btnOpenAbout).setOnClickListener(v ->
                startActivity(new Intent(this, AboutActivity.class))
        );

        switchWifiOnly.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefsManager.setWifiOnlySync(isChecked)
        );

        rgThemeMode.setOnCheckedChangeListener((group, checkedId) -> {
            if (suppressThemeCallback) {
                return;
            }
            int mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            if (checkedId == R.id.rbThemeLight) {
                mode = AppCompatDelegate.MODE_NIGHT_NO;
            } else if (checkedId == R.id.rbThemeDark) {
                mode = AppCompatDelegate.MODE_NIGHT_YES;
            }
            if (prefsManager.getThemeMode() != mode) {
                prefsManager.setThemeMode(mode);
                AppCompatDelegate.setDefaultNightMode(mode);
            }
        });
    }

    private void loadPreferencesIntoUi() {
        etVisitorName.setText(prefsManager.getVisitorName());
        etVisitorEmail.setText(prefsManager.getVisitorEmail());
        etPassportGoal.setText(String.valueOf(prefsManager.getPassportGoal()));
        switchWifiOnly.setChecked(prefsManager.isWifiOnlySync());

        suppressThemeCallback = true;
        int currentMode = prefsManager.getThemeMode();
        if (currentMode == AppCompatDelegate.MODE_NIGHT_NO) {
            rgThemeMode.check(R.id.rbThemeLight);
        } else if (currentMode == AppCompatDelegate.MODE_NIGHT_YES) {
            rgThemeMode.check(R.id.rbThemeDark);
        } else {
            rgThemeMode.check(R.id.rbThemeSystem);
        }
        suppressThemeCallback = false;
    }

    private void saveProfile() {
        String name = etVisitorName.getText() != null ? etVisitorName.getText().toString().trim() : "";
        String email = etVisitorEmail.getText() != null ? etVisitorEmail.getText().toString().trim() : "";
        String goalText = etPassportGoal.getText() != null ? etPassportGoal.getText().toString().trim() : "";

        final int goal;
        try {
            goal = Integer.parseInt(goalText);
            if (goal < 1) {
                showSnackbar(R.string.msg_goal_invalid);
                return;
            }
        } catch (NumberFormatException e) {
            showSnackbar(R.string.msg_goal_invalid);
            return;
        }

        prefsManager.setVisitorName(name);
        prefsManager.setVisitorEmail(email);
        prefsManager.setPassportGoal(goal);
        showSnackbar(R.string.msg_profile_saved);
    }

    private void refreshSyncMetadata() {
        String source = prefsManager.getSyncSource();
        String version = prefsManager.getProgrammeVersion();
        long lastSyncUtc = prefsManager.getLastSyncUtc();

        tvSyncSource.setText(getString(R.string.settings_sync_source, source));
        tvSyncVersion.setText(getString(R.string.settings_sync_version, version.isEmpty() ? "—" : version));
        String lastSyncLabel = lastSyncUtc > 0L
                ? DateTimeUtils.formatDateTime(lastSyncUtc)
                : getString(R.string.settings_sync_never);
        tvSyncLastChecked.setText(getString(R.string.settings_sync_last, lastSyncLabel));

        if (Constants.REMOTE_PROGRAMME_URL.trim().isEmpty()) {
            tvEndpointStatus.setText(R.string.settings_endpoint_unconfigured);
        } else {
            tvEndpointStatus.setText(R.string.settings_endpoint_configured);
        }
    }

    private void updateSyncProgressUi(boolean inProgress) {
        layoutSyncProgress.setVisibility(inProgress ? View.VISIBLE : View.GONE);
        btnCheckUpdates.setEnabled(!inProgress);
    }

    @Override
    public void onSyncStarted() {
        if (!isUiActive()) {
            return;
        }
        updateSyncProgressUi(true);
    }

    @Override
    public void onSyncFinished(SyncResult result) {
        if (!isUiActive()) {
            return;
        }
        updateSyncProgressUi(false);
        refreshSyncMetadata();
        if (result != null && !result.getMessage().isEmpty()) {
            tvSyncResultMessage.setVisibility(View.VISIBLE);
            tvSyncResultMessage.setText(result.getMessage());
            showSnackbar(result.getMessage());
        }
    }

    private void showSnackbar(int messageResId) {
        Snackbar.make(findViewById(R.id.main), messageResId, Snackbar.LENGTH_SHORT).show();
    }

    private void showSnackbar(String message) {
        Snackbar.make(findViewById(R.id.main), message, Snackbar.LENGTH_SHORT).show();
    }
}

