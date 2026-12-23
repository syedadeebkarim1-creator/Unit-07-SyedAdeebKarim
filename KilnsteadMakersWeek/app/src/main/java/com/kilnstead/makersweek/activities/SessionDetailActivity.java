package com.kilnstead.makersweek.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.database.PassportRepository;
import com.kilnstead.makersweek.database.ProgrammeRepository;
import com.kilnstead.makersweek.models.Session;
import com.kilnstead.makersweek.models.SessionListItem;
import com.kilnstead.makersweek.utils.AppExecutors;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.DateTimeUtils;

/**
 * Displays full details for a single session, bookmark toggle, studio-code-verified Passport
 * stamping dialog, personal note editor, venue navigation link, and share intent.
 */
public class SessionDetailActivity extends BaseAppActivity {

    private static final String STATE_FAILED_ATTEMPTS = "state_failed_attempts";
    private static final String STATE_COOLDOWN_UNTIL = "state_cooldown_until";
    private static final String STATE_STAMP_DIALOG_OPEN = "state_stamp_dialog_open";
    private static final String STATE_STAMP_DIALOG_DRAFT = "state_stamp_dialog_draft";
    private static final String STATE_STAMP_DIALOG_ERROR = "state_stamp_dialog_error";

    private ProgrammeRepository programmeRepository;
    private PassportRepository passportRepository;

    private String sessionId;
    private SessionListItem currentItem;
    private int failedAttempts = 0;
    private long cooldownUntilElapsedMs = 0L;
    private boolean pendingReopenStampDialog = false;
    private String pendingStampDraft = "";
    private String pendingStampError = "";

    private AlertDialog activeStampDialog;
    private EditText activeDialogCodeInput;
    private TextView activeDialogErrorView;

    private View layoutLoading;
    private View layoutError;
    private TextView tvDetailError;
    private View scrollContent;
    private TextView tvCategory;
    private TextView tvStatus;
    private TextView tvTitle;
    private TextView tvMaker;
    private TextView tvDateTime;
    private MaterialButton btnBookmark;
    private Button btnShare;
    private View layoutStampVerified;
    private TextView tvStampVerifiedLabel;
    private TextView tvStampVerifiedTime;
    private Button btnVerifyStamp;
    private TextView tvStampUnavailable;
    private View cardVenue;
    private TextView tvVenueName;
    private TextView tvSummary;
    private TextView tvMaterialsHeading;
    private TextView tvMaterials;
    private EditText etPersonalNote;
    private Button btnSaveNote;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_session_detail);
        applyStandardWindowInsets();
        setupToolbar(R.id.toolbar, R.string.title_session_detail, true);

        programmeRepository = new ProgrammeRepository(this);
        passportRepository = new PassportRepository(this);

        if (savedInstanceState != null) {
            failedAttempts = savedInstanceState.getInt(STATE_FAILED_ATTEMPTS, 0);
            cooldownUntilElapsedMs = savedInstanceState.getLong(STATE_COOLDOWN_UNTIL, 0L);
            pendingReopenStampDialog = savedInstanceState.getBoolean(STATE_STAMP_DIALOG_OPEN, false);
            pendingStampDraft = savedInstanceState.getString(STATE_STAMP_DIALOG_DRAFT, "");
            pendingStampError = savedInstanceState.getString(STATE_STAMP_DIALOG_ERROR, "");
        }

        sessionId = getIntent().getStringExtra(Constants.EXTRA_SESSION_ID);
        bindViews();

        if (sessionId == null || sessionId.trim().isEmpty()) {
            showError(R.string.msg_session_not_found);
            return;
        }
        loadSession();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FAILED_ATTEMPTS, failedAttempts);
        outState.putLong(STATE_COOLDOWN_UNTIL, cooldownUntilElapsedMs);
        boolean dialogOpen = activeStampDialog != null && activeStampDialog.isShowing();
        outState.putBoolean(STATE_STAMP_DIALOG_OPEN, dialogOpen);
        if (dialogOpen) {
            String draft = activeDialogCodeInput != null && activeDialogCodeInput.getText() != null
                    ? activeDialogCodeInput.getText().toString()
                    : "";
            String errorText = activeDialogErrorView != null
                    && activeDialogErrorView.getVisibility() == View.VISIBLE
                    && activeDialogErrorView.getText() != null
                    ? activeDialogErrorView.getText().toString()
                    : "";
            outState.putString(STATE_STAMP_DIALOG_DRAFT, draft);
            outState.putString(STATE_STAMP_DIALOG_ERROR, errorText);
        }
    }

    @Override
    protected void onDestroy() {
        if (activeStampDialog != null) {
            if (activeStampDialog.isShowing()) {
                activeStampDialog.dismiss();
            }
            activeStampDialog = null;
            activeDialogCodeInput = null;
            activeDialogErrorView = null;
        }
        super.onDestroy();
    }

    private void bindViews() {
        layoutLoading = findViewById(R.id.layoutDetailLoading);
        layoutError = findViewById(R.id.layoutDetailError);
        tvDetailError = findViewById(R.id.tvDetailError);
        scrollContent = findViewById(R.id.scrollDetailContent);
        tvCategory = findViewById(R.id.tvDetailCategory);
        tvStatus = findViewById(R.id.tvDetailStatus);
        tvTitle = findViewById(R.id.tvDetailTitle);
        tvMaker = findViewById(R.id.tvDetailMaker);
        tvDateTime = findViewById(R.id.tvDetailDateTime);
        btnBookmark = findViewById(R.id.btnBookmark);
        btnShare = findViewById(R.id.btnShareSession);
        layoutStampVerified = findViewById(R.id.layoutStampVerified);
        tvStampVerifiedLabel = findViewById(R.id.tvStampVerifiedLabel);
        tvStampVerifiedTime = findViewById(R.id.tvStampVerifiedTime);
        btnVerifyStamp = findViewById(R.id.btnVerifyStamp);
        tvStampUnavailable = findViewById(R.id.tvStampUnavailable);
        cardVenue = findViewById(R.id.cardDetailVenue);
        tvVenueName = findViewById(R.id.tvDetailVenueName);
        tvSummary = findViewById(R.id.tvDetailSummary);
        tvMaterialsHeading = findViewById(R.id.tvDetailMaterialsHeading);
        tvMaterials = findViewById(R.id.tvDetailMaterials);
        etPersonalNote = findViewById(R.id.etPersonalNote);
        btnSaveNote = findViewById(R.id.btnSaveNote);

        btnBookmark.setOnClickListener(v -> toggleBookmark());
        btnShare.setOnClickListener(v -> shareSession());
        btnVerifyStamp.setOnClickListener(v -> showVerifyStampDialog("", ""));
        btnSaveNote.setOnClickListener(v -> saveNote());
        cardVenue.setOnClickListener(v -> openVenueDetail());
    }

    private void loadSession() {
        layoutLoading.setVisibility(View.VISIBLE);
        layoutError.setVisibility(View.GONE);
        scrollContent.setVisibility(View.GONE);

        AppExecutors.runOnDbThread(() -> {
            try {
                SessionListItem item = programmeRepository.getSessionDetailItem(sessionId);
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    if (item == null) {
                        showError(R.string.msg_session_not_found);
                        return;
                    }
                    currentItem = item;
                    layoutLoading.setVisibility(View.GONE);
                    scrollContent.setVisibility(View.VISIBLE);
                    bindItem(item);
                    if (pendingReopenStampDialog) {
                        String draft = pendingStampDraft;
                        String error = pendingStampError;
                        pendingReopenStampDialog = false;
                        pendingStampDraft = "";
                        pendingStampError = "";
                        if (!item.isStamped() && item.getSession().hasStampCode()) {
                            showVerifyStampDialog(draft, error);
                        }
                    } else if (getIntent().getBooleanExtra(Constants.EXTRA_OPEN_NOTE, false)) {
                        etPersonalNote.requestFocus();
                    }
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (isUiActive()) {
                        showError(R.string.error_generic_load);
                    }
                });
            }
        });
    }

    private void bindItem(SessionListItem item) {
        Session session = item.getSession();

        tvCategory.setText(session.getCategory());
        tvTitle.setText(session.getTitle());
        tvMaker.setText(getString(R.string.label_hosted_by, session.getMakerName()));

        String timeRange = DateTimeUtils.formatTimeRange(
                session.getStartTimeUtc(),
                session.getEndTimeUtc()
        );
        tvDateTime.setText(session.getDayLabel() + " · " + timeRange);

        if (!session.isActive()) {
            tvStatus.setVisibility(View.VISIBLE);
            tvStatus.setText(R.string.status_archived);
            tvStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.kmw_surface_subtle));
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.kmw_on_surface_muted));
        } else if (Constants.SESSION_STATUS_CANCELLED.equals(session.getStatus())) {
            tvStatus.setVisibility(View.VISIBLE);
            tvStatus.setText(R.string.status_cancelled);
            tvStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.kmw_status_error_bg));
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.kmw_status_error_fg));
        } else if (Constants.SESSION_STATUS_RESCHEDULED.equals(session.getStatus())) {
            tvStatus.setVisibility(View.VISIBLE);
            tvStatus.setText(R.string.status_rescheduled);
            tvStatus.setBackgroundColor(ContextCompat.getColor(this, R.color.kmw_status_warning_bg));
            tvStatus.setTextColor(ContextCompat.getColor(this, R.color.kmw_status_warning_fg));
        } else {
            tvStatus.setVisibility(View.GONE);
        }

        btnBookmark.setText(item.isBookmarked() ? R.string.action_bookmark_remove : R.string.action_bookmark_add);
        btnBookmark.setIconResource(item.isBookmarked() ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark_outline);

        if (item.isStamped()) {
            layoutStampVerified.setVisibility(View.VISIBLE);
            btnVerifyStamp.setVisibility(View.GONE);
            tvStampUnavailable.setVisibility(View.GONE);
            String method = item.getStampMethod() != null ? item.getStampMethod() : Constants.STAMP_METHOD_CODE_VERIFIED;
            tvStampVerifiedLabel.setText(getString(R.string.label_stamp_verified, method));
            if (item.getStampedAtUtc() != null) {
                tvStampVerifiedTime.setText(getString(
                        R.string.label_stamp_verified_time,
                        DateTimeUtils.formatDateTime(item.getStampedAtUtc())
                ));
                tvStampVerifiedTime.setVisibility(View.VISIBLE);
            } else {
                tvStampVerifiedTime.setVisibility(View.GONE);
            }
        } else if (session.hasStampCode()) {
            layoutStampVerified.setVisibility(View.GONE);
            btnVerifyStamp.setVisibility(View.VISIBLE);
            tvStampUnavailable.setVisibility(View.GONE);
        } else {
            layoutStampVerified.setVisibility(View.GONE);
            btnVerifyStamp.setVisibility(View.GONE);
            tvStampUnavailable.setVisibility(View.VISIBLE);
        }

        tvVenueName.setText(item.getVenueName() + " · " + item.getVenueZone());
        tvSummary.setText(session.getSummary());

        if (session.getMaterialsNote().isEmpty()) {
            tvMaterialsHeading.setVisibility(View.GONE);
            tvMaterials.setVisibility(View.GONE);
        } else {
            tvMaterialsHeading.setVisibility(View.VISIBLE);
            tvMaterials.setVisibility(View.VISIBLE);
            tvMaterials.setText(session.getMaterialsNote());
        }

        if (etPersonalNote.getText().toString().isEmpty() && !item.getPersonalNote().isEmpty()) {
            etPersonalNote.setText(item.getPersonalNote());
        }
    }

    private void toggleBookmark() {
        if (currentItem == null) {
            return;
        }
        boolean targetState = !currentItem.isBookmarked();
        btnBookmark.setEnabled(false);

        AppExecutors.runOnDbThread(() -> {
            try {
                passportRepository.setBookmarked(sessionId, targetState, System.currentTimeMillis());
                SessionListItem refreshed = programmeRepository.getSessionDetailItem(sessionId);
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    btnBookmark.setEnabled(true);
                    if (refreshed != null) {
                        currentItem = refreshed;
                        bindItem(refreshed);
                    }
                    showSnackbar(targetState ? R.string.msg_bookmark_added : R.string.msg_bookmark_removed);
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    btnBookmark.setEnabled(true);
                    showSnackbar(R.string.error_generic_load);
                });
            }
        });
    }

    private void saveNote() {
        if (currentItem == null) {
            return;
        }
        String noteText = etPersonalNote.getText() != null ? etPersonalNote.getText().toString() : "";
        btnSaveNote.setEnabled(false);

        AppExecutors.runOnDbThread(() -> {
            try {
                passportRepository.savePersonalNote(sessionId, noteText, System.currentTimeMillis());
                SessionListItem refreshed = programmeRepository.getSessionDetailItem(sessionId);
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    btnSaveNote.setEnabled(true);
                    if (refreshed != null) {
                        currentItem = refreshed;
                    }
                    showSnackbar(R.string.msg_note_saved);
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    btnSaveNote.setEnabled(true);
                    showSnackbar(R.string.error_generic_load);
                });
            }
        });
    }

    private void showVerifyStampDialog(String initialDraft, String initialError) {
        if (currentItem == null || currentItem.isStamped()) {
            return;
        }
        if (activeStampDialog != null && activeStampDialog.isShowing()) {
            return;
        }
        long remainingMs = cooldownUntilElapsedMs - SystemClock.elapsedRealtime();
        if (remainingMs > 0) {
            long seconds = Math.max(1L, (remainingMs + 999L) / 1000L);
            showSnackbar(getString(R.string.msg_stamp_cooldown, seconds));
            return;
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_verify_stamp, null);
        EditText etCode = dialogView.findViewById(R.id.etStudioCode);
        TextView tvError = dialogView.findViewById(R.id.tvDialogCodeError);
        if (initialDraft != null && !initialDraft.isEmpty()) {
            etCode.setText(initialDraft);
            etCode.setSelection(initialDraft.length());
        }
        if (initialError != null && !initialError.isEmpty()) {
            tvError.setVisibility(View.VISIBLE);
            tvError.setText(initialError);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_stamp_title)
                .setView(dialogView)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_verify, null)
                .create();

        activeStampDialog = dialog;
        activeDialogCodeInput = etCode;
        activeDialogErrorView = tvError;

        dialog.setOnDismissListener(d -> {
            if (activeStampDialog == dialog) {
                activeStampDialog = null;
                activeDialogCodeInput = null;
                activeDialogErrorView = null;
            }
        });

        dialog.setOnShowListener(d -> {
            Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                String entered = etCode.getText() != null ? etCode.getText().toString().trim() : "";
                if (entered.isEmpty()) {
                    tvError.setVisibility(View.VISIBLE);
                    tvError.setText(R.string.msg_stamp_empty);
                    return;
                }
                positive.setEnabled(false);
                AppExecutors.runOnDbThread(() -> {
                    try {
                        PassportRepository.StampVerificationResult result =
                                passportRepository.verifyAndStamp(sessionId, entered, System.currentTimeMillis());
                        SessionListItem refreshed = result == PassportRepository.StampVerificationResult.VERIFIED
                                ? programmeRepository.getSessionDetailItem(sessionId)
                                : null;
                        AppExecutors.runOnMainThread(() -> {
                            if (!isUiActive() || activeStampDialog != dialog || !dialog.isShowing()) {
                                return;
                            }
                            positive.setEnabled(true);
                            if (result == PassportRepository.StampVerificationResult.VERIFIED) {
                                failedAttempts = 0;
                                cooldownUntilElapsedMs = 0L;
                                if (refreshed != null) {
                                    currentItem = refreshed;
                                    bindItem(refreshed);
                                }
                                dialog.dismiss();
                                showSnackbar(R.string.msg_stamp_verified);
                            } else if (result == PassportRepository.StampVerificationResult.ALREADY_STAMPED) {
                                dialog.dismiss();
                                showSnackbar(R.string.msg_stamp_already);
                            } else {
                                failedAttempts++;
                                if (failedAttempts >= Constants.STAMP_MAX_FAILED_ATTEMPTS) {
                                    cooldownUntilElapsedMs = SystemClock.elapsedRealtime() + Constants.STAMP_COOLDOWN_MS;
                                    failedAttempts = 0;
                                    dialog.dismiss();
                                    showSnackbar(getString(
                                            R.string.msg_stamp_cooldown,
                                            Constants.STAMP_COOLDOWN_MS / 1000L
                                    ));
                                } else {
                                    tvError.setVisibility(View.VISIBLE);
                                    tvError.setText(R.string.msg_stamp_invalid);
                                }
                            }
                        });
                    } catch (RuntimeException e) {
                        AppExecutors.runOnMainThread(() -> {
                            if (!isUiActive() || activeStampDialog != dialog || !dialog.isShowing()) {
                                return;
                            }
                            positive.setEnabled(true);
                            tvError.setVisibility(View.VISIBLE);
                            tvError.setText(R.string.error_generic_load);
                        });
                    }
                });
            });
        });
        dialog.show();
    }

    private void openVenueDetail() {
        if (currentItem == null) {
            return;
        }
        Intent intent = new Intent(this, VenueDetailActivity.class);
        intent.putExtra(Constants.EXTRA_VENUE_ID, currentItem.getSession().getVenueId());
        startActivity(intent);
    }

    private void shareSession() {
        if (currentItem == null) {
            return;
        }
        Session s = currentItem.getSession();
        String timeRange = DateTimeUtils.formatTimeRange(s.getStartTimeUtc(), s.getEndTimeUtc());
        String shareBody = getString(
                R.string.share_session_text,
                s.getTitle(),
                s.getCategory(),
                s.getDayLabel(),
                timeRange,
                currentItem.getVenueName(),
                currentItem.getVenueZone()
        );
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_TEXT, shareBody);
        startActivity(Intent.createChooser(sendIntent, getString(R.string.share_session_chooser)));
    }

    private void showError(int messageResId) {
        layoutLoading.setVisibility(View.GONE);
        scrollContent.setVisibility(View.GONE);
        layoutError.setVisibility(View.VISIBLE);
        tvDetailError.setText(messageResId);
    }

    private void showSnackbar(int messageResId) {
        Snackbar.make(findViewById(R.id.main), messageResId, Snackbar.LENGTH_SHORT).show();
    }

    private void showSnackbar(String message) {
        Snackbar.make(findViewById(R.id.main), message, Snackbar.LENGTH_SHORT).show();
    }
}

