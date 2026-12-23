package com.kilnstead.makersweek.activities;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.kilnstead.makersweek.R;

/**
 * Displays the required learner ID, app version, programme data status, and the documented
 * offline studio-code verification note.
 */
public class AboutActivity extends BaseAppActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        applyStandardWindowInsets();
        setupToolbar(R.id.toolbar, R.string.title_about, true);

        TextView tvLearnerId = findViewById(R.id.tvAboutLearnerId);
        TextView tvVersion = findViewById(R.id.tvAboutVersion);
        TextView tvDataSource = findViewById(R.id.tvAboutDataSource);
        TextView tvDataVersion = findViewById(R.id.tvAboutDataVersion);

        tvLearnerId.setText(R.string.learner_id);
        tvVersion.setText(readAppVersionLabel());

        String source = prefsManager.getSyncSource();
        String version = prefsManager.getProgrammeVersion();
        tvDataSource.setText(getString(R.string.about_data_source, source));
        tvDataVersion.setText(getString(
                R.string.about_data_version,
                version.isEmpty() ? "—" : version
        ));
    }

    private String readAppVersionLabel() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                    ? info.getLongVersionCode()
                    : info.versionCode;
            return getString(R.string.about_version, info.versionName, code);
        } catch (PackageManager.NameNotFoundException e) {
            return getString(R.string.about_version, "1.0", 1L);
        }
    }
}

