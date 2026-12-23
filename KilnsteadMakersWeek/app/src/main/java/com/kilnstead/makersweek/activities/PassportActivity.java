package com.kilnstead.makersweek.activities;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.snackbar.Snackbar;
import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.adapters.PassportAdapter;
import com.kilnstead.makersweek.database.PassportRepository;
import com.kilnstead.makersweek.models.PassportExportItem;
import com.kilnstead.makersweek.utils.AppExecutors;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.PassportExporter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Displays the visitor's Maker Passport progress, personal notes, and three selectable filters:
 * All (default), Stamped, and Bookmarked. Supports plain-text ({@code .txt}) export via the
 * Storage Access Framework and secure {@link FileProvider} sharing.
 */
public class PassportActivity extends BaseAppActivity {

    private static final String STATE_FILTER = "state_passport_filter";
    private static final int FILTER_ALL = 0;
    private static final int FILTER_STAMPED = 1;
    private static final int FILTER_BOOKMARKED = 2;

    private PassportRepository passportRepository;
    private PassportAdapter adapter;
    private ActivityResultLauncher<Intent> createDocumentLauncher;

    private List<PassportExportItem> allEntries = new ArrayList<>();
    private int currentFilter = FILTER_ALL;
    private int stampedCount = 0;
    private int bookmarkedCount = 0;

    private TextView tvVisitor;
    private TextView tvProgressText;
    private ProgressBar progressBar;
    private TextView tvSavedSummary;
    private MaterialButtonToggleGroup toggleFilter;
    private RecyclerView rvEntries;
    private View layoutLoading;
    private View layoutEmpty;
    private TextView tvEmptyTitle;
    private TextView tvEmptyDesc;
    private View btnRetry;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_passport);
        applyStandardWindowInsets();
        setupToolbar(R.id.toolbar, R.string.title_passport, true);

        passportRepository = new PassportRepository(this);
        if (savedInstanceState != null) {
            currentFilter = savedInstanceState.getInt(STATE_FILTER, FILTER_ALL);
        }

        createDocumentLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri targetUri = result.getData().getData();
                        if (targetUri != null) {
                            writeExportToUri(targetUri);
                        } else {
                            showSnackbar(R.string.msg_export_failed);
                        }
                    } else if (result.getResultCode() == Activity.RESULT_CANCELED) {
                        showSnackbar(R.string.msg_export_cancelled);
                    }
                }
        );

        bindViews();
        loadPassportData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            loadPassportData();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FILTER, currentFilter);
    }

    private void bindViews() {
        tvVisitor = findViewById(R.id.tvPassportVisitor);
        tvProgressText = findViewById(R.id.tvPassportProgressText);
        progressBar = findViewById(R.id.progressPassportPage);
        tvSavedSummary = findViewById(R.id.tvPassportSavedSummary);
        toggleFilter = findViewById(R.id.togglePassportFilter);
        rvEntries = findViewById(R.id.rvPassportEntries);
        layoutLoading = findViewById(R.id.layoutPassportLoading);
        layoutEmpty = findViewById(R.id.layoutPassportEmpty);
        tvEmptyTitle = findViewById(R.id.tvPassportEmptyTitle);
        tvEmptyDesc = findViewById(R.id.tvPassportEmptyDesc);
        btnRetry = findViewById(R.id.btnPassportRetry);

        rvEntries.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PassportAdapter(item -> {
            Intent intent = new Intent(this, SessionDetailActivity.class);
            intent.putExtra(Constants.EXTRA_SESSION_ID, item.getEntry().getSessionId());
            intent.putExtra(Constants.EXTRA_OPEN_NOTE, true);
            startActivity(intent);
        });
        rvEntries.setAdapter(adapter);

        int initialCheckedId = currentFilter == FILTER_STAMPED
                ? R.id.btnFilterStamped
                : (currentFilter == FILTER_BOOKMARKED ? R.id.btnFilterBookmarked : R.id.btnFilterAll);
        toggleFilter.check(initialCheckedId);
        toggleFilter.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            if (checkedId == R.id.btnFilterStamped) {
                currentFilter = FILTER_STAMPED;
            } else if (checkedId == R.id.btnFilterBookmarked) {
                currentFilter = FILTER_BOOKMARKED;
            } else {
                currentFilter = FILTER_ALL;
            }
            applyCurrentFilter();
        });

        findViewById(R.id.btnExportPassport).setOnClickListener(v -> launchSafExport());
        findViewById(R.id.btnSharePassport).setOnClickListener(v -> shareExportFile());
        btnRetry.setOnClickListener(v -> loadPassportData());
    }

    private void loadPassportData() {
        layoutLoading.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        rvEntries.setVisibility(View.GONE);
        btnRetry.setVisibility(View.GONE);

        AppExecutors.runOnDbThread(() -> {
            try {
                List<PassportExportItem> items = passportRepository.getExportItems(false);
                int stamped = passportRepository.getStampedCount();
                int bookmarked = passportRepository.getBookmarkedCount();
                int goal = prefsManager.getPassportGoal();
                String visitorName = prefsManager.getVisitorName();

                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    allEntries = items;
                    stampedCount = stamped;
                    bookmarkedCount = bookmarked;
                    layoutLoading.setVisibility(View.GONE);
                    bindSummary(visitorName, stamped, bookmarked, goal);
                    applyCurrentFilter();
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    layoutLoading.setVisibility(View.GONE);
                    rvEntries.setVisibility(View.GONE);
                    layoutEmpty.setVisibility(View.VISIBLE);
                    tvEmptyTitle.setText(R.string.error_generic_load);
                    tvEmptyDesc.setText(R.string.empty_passport_all_desc);
                    btnRetry.setVisibility(View.VISIBLE);
                });
            }
        });
    }

    private void bindSummary(String visitorName, int stamped, int bookmarked, int goal) {
        String displayVisitor = visitorName.isEmpty()
                ? getString(R.string.passport_visitor_default)
                : visitorName;
        int safeGoal = Math.max(1, goal);
        tvVisitor.setText(displayVisitor);
        tvProgressText.setText(getString(R.string.home_passport_count, stamped, safeGoal));
        progressBar.setMax(safeGoal);
        progressBar.setProgress(Math.min(stamped, safeGoal));
        tvSavedSummary.setText(getString(R.string.home_saved_count, bookmarked));
    }

    private void applyCurrentFilter() {
        List<PassportExportItem> filtered = new ArrayList<>();
        for (PassportExportItem item : allEntries) {
            if (currentFilter == FILTER_STAMPED && !item.getEntry().isStamped()) {
                continue;
            }
            if (currentFilter == FILTER_BOOKMARKED && !item.getEntry().isBookmarked()) {
                continue;
            }
            filtered.add(item);
        }

        adapter.submitList(filtered);
        if (filtered.isEmpty()) {
            rvEntries.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
            tvEmptyTitle.setText(R.string.empty_passport_title);
            if (currentFilter == FILTER_STAMPED) {
                tvEmptyDesc.setText(R.string.empty_passport_stamped_desc);
            } else if (currentFilter == FILTER_BOOKMARKED) {
                tvEmptyDesc.setText(R.string.empty_passport_bookmarked_desc);
            } else {
                tvEmptyDesc.setText(R.string.empty_passport_all_desc);
            }
        } else {
            layoutEmpty.setVisibility(View.GONE);
            rvEntries.setVisibility(View.VISIBLE);
        }
    }

    private void launchSafExport() {
        String fileName = PassportExporter.buildSuggestedFileName(System.currentTimeMillis());
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, fileName);
        createDocumentLauncher.launch(intent);
    }

    private void writeExportToUri(Uri targetUri) {
        AppExecutors.runOnDbThread(() -> {
            try {
                String content = buildExportText(System.currentTimeMillis());
                try (OutputStream out = getContentResolver().openOutputStream(targetUri, "wt")) {
                    PassportExporter.writeUtf8(out, content);
                }
                AppExecutors.runOnMainThread(() -> {
                    if (isUiActive()) {
                        showSnackbar(R.string.msg_export_saved);
                    }
                });
            } catch (IOException | RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (isUiActive()) {
                        showSnackbar(R.string.msg_export_failed);
                    }
                });
            }
        });
    }

    private void shareExportFile() {
        AppExecutors.runOnDbThread(() -> {
            try {
                long nowUtc = System.currentTimeMillis();
                String content = buildExportText(nowUtc);
                String fileName = PassportExporter.buildSuggestedFileName(nowUtc);

                File exportsDir = new File(getCacheDir(), "exports");
                if (!exportsDir.exists() && !exportsDir.mkdirs()) {
                    throw new IOException("Could not create exports cache directory.");
                }
                File exportFile = new File(exportsDir, fileName);
                try (FileOutputStream fos = new FileOutputStream(exportFile)) {
                    PassportExporter.writeUtf8(fos, content);
                }

                Uri contentUri = FileProvider.getUriForFile(
                        this,
                        getPackageName() + ".fileprovider",
                        exportFile
                );

                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    Intent sendIntent = new Intent(Intent.ACTION_SEND);
                    sendIntent.setType("text/plain");
                    sendIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
                    sendIntent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.title_passport));
                    sendIntent.setClipData(ClipData.newRawUri(fileName, contentUri));
                    sendIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(
                            sendIntent,
                            getString(R.string.share_passport_chooser)
                    ));
                });
            } catch (IOException | RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (isUiActive()) {
                        showSnackbar(R.string.msg_share_failed);
                    }
                });
            }
        });
    }

    private String buildExportText(long exportedAtUtc) {
        List<PassportExportItem> items = passportRepository.getExportItems(false);
        int stamped = passportRepository.getStampedCount();
        int bookmarked = passportRepository.getBookmarkedCount();
        int goal = prefsManager.getPassportGoal();
        return PassportExporter.formatPlainText(
                items,
                getString(R.string.learner_id),
                prefsManager.getVisitorName(),
                prefsManager.getVisitorEmail(),
                stamped,
                bookmarked,
                goal,
                exportedAtUtc
        );
    }

    private void showSnackbar(int messageResId) {
        Snackbar.make(findViewById(R.id.main), messageResId, Snackbar.LENGTH_SHORT).show();
    }
}
