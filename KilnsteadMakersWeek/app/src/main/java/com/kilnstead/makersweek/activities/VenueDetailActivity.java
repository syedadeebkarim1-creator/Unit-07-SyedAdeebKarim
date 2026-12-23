package com.kilnstead.makersweek.activities;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.database.ProgrammeRepository;
import com.kilnstead.makersweek.models.Venue;
import com.kilnstead.makersweek.utils.AppExecutors;
import com.kilnstead.makersweek.utils.Constants;

import java.util.Locale;

/**
 * Displays metadata and accessibility details for a single studio/venue, with actions to
 * browse sessions hosted there or launch an external maps app when coordinates exist.
 */
public class VenueDetailActivity extends BaseAppActivity {

    private ProgrammeRepository programmeRepository;
    private String venueId;
    private Venue currentVenue;

    private View layoutLoading;
    private View layoutError;
    private TextView tvVenueError;
    private View scrollContent;
    private TextView tvZone;
    private TextView tvName;
    private TextView tvDescription;
    private TextView tvMapRef;
    private TextView tvHours;
    private TextView tvAccess;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_venue_detail);
        applyStandardWindowInsets();
        setupToolbar(R.id.toolbar, R.string.title_venue_detail, true);

        programmeRepository = new ProgrammeRepository(this);
        venueId = getIntent().getStringExtra(Constants.EXTRA_VENUE_ID);

        layoutLoading = findViewById(R.id.layoutVenueLoading);
        layoutError = findViewById(R.id.layoutVenueError);
        tvVenueError = findViewById(R.id.tvVenueDetailError);
        scrollContent = findViewById(R.id.scrollVenueContent);
        tvZone = findViewById(R.id.tvVenueDetailZone);
        tvName = findViewById(R.id.tvVenueDetailName);
        tvDescription = findViewById(R.id.tvVenueDetailDescription);
        tvMapRef = findViewById(R.id.tvVenueDetailMapRef);
        tvHours = findViewById(R.id.tvVenueDetailHours);
        tvAccess = findViewById(R.id.tvVenueDetailAccess);

        findViewById(R.id.btnViewVenueSessions).setOnClickListener(v -> openFilteredProgramme());
        findViewById(R.id.btnOpenVenueGuide).setOnClickListener(v -> openVenueGuide());
        findViewById(R.id.btnOpenAccessibilityGuide).setOnClickListener(v -> openAccessibilityGuide());
        findViewById(R.id.btnVenueDirections).setOnClickListener(v -> openMapsDirections());

        if (venueId == null || venueId.trim().isEmpty()) {
            showError(R.string.msg_venue_not_found);
            return;
        }
        loadVenue();
    }

    private void loadVenue() {
        layoutLoading.setVisibility(View.VISIBLE);
        layoutError.setVisibility(View.GONE);
        scrollContent.setVisibility(View.GONE);

        AppExecutors.runOnDbThread(() -> {
            try {
                Venue venue = programmeRepository.getVenueById(venueId);
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    if (venue == null) {
                        showError(R.string.msg_venue_not_found);
                        return;
                    }
                    currentVenue = venue;
                    layoutLoading.setVisibility(View.GONE);
                    scrollContent.setVisibility(View.VISIBLE);
                    bindVenue(venue);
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

    private void bindVenue(Venue venue) {
        tvZone.setText(venue.getZone());
        tvName.setText(venue.getName());
        tvDescription.setText(venue.getDescription());
        tvMapRef.setText(venue.getMapReference().isEmpty() ? "—" : venue.getMapReference());
        tvHours.setText(venue.getOpenHours().isEmpty() ? "—" : venue.getOpenHours());

        if (venue.isAccessible()) {
            tvAccess.setText(R.string.badge_accessible);
            tvAccess.setBackgroundColor(ContextCompat.getColor(this, R.color.kmw_status_verified_bg));
            tvAccess.setTextColor(ContextCompat.getColor(this, R.color.kmw_status_verified_fg));
        } else {
            tvAccess.setText(R.string.badge_limited_access);
            tvAccess.setBackgroundColor(ContextCompat.getColor(this, R.color.kmw_status_warning_bg));
            tvAccess.setTextColor(ContextCompat.getColor(this, R.color.kmw_status_warning_fg));
        }
    }

    private void openFilteredProgramme() {
        if (currentVenue == null) {
            return;
        }
        Intent intent = new Intent(this, ProgrammeActivity.class);
        intent.putExtra(Constants.EXTRA_FILTER_MODE, Constants.FILTER_MODE_VENUE);
        intent.putExtra(Constants.EXTRA_VENUE_ID, currentVenue.getVenueId());
        startActivity(intent);
    }

    private void openVenueGuide() {
        if (currentVenue == null) {
            return;
        }
        String assetPath = currentVenue.getGuideAssetPath();
        Intent intent = new Intent(this, GuideWebViewActivity.class);
        if (assetPath != null && !assetPath.trim().isEmpty()) {
            intent.putExtra(Constants.EXTRA_GUIDE_ASSET, assetPath);
        } else {
            intent.putExtra(Constants.EXTRA_GUIDE_ASSET, Constants.ASSET_GUIDE_VENUE);
            intent.putExtra(Constants.EXTRA_GUIDE_ANCHOR, currentVenue.getVenueId());
        }
        intent.putExtra(Constants.EXTRA_GUIDE_TITLE, getString(R.string.title_venue_guide));
        startActivity(intent);
    }

    private void openAccessibilityGuide() {
        Intent intent = new Intent(this, GuideWebViewActivity.class);
        intent.putExtra(Constants.EXTRA_GUIDE_ASSET, Constants.ASSET_GUIDE_ACCESSIBILITY);
        intent.putExtra(Constants.EXTRA_GUIDE_TITLE, getString(R.string.title_accessibility_guide));
        startActivity(intent);
    }

    private void openMapsDirections() {
        if (currentVenue == null) {
            return;
        }
        if (!currentVenue.hasCoordinates()) {
            Snackbar.make(findViewById(R.id.main), R.string.msg_directions_unavailable, Snackbar.LENGTH_SHORT).show();
            return;
        }
        String label = Uri.encode(currentVenue.getName());
        String uriString = String.format(
                Locale.US,
                "geo:%f,%f?q=%f,%f(%s)",
                currentVenue.getLatitude(),
                currentVenue.getLongitude(),
                currentVenue.getLatitude(),
                currentVenue.getLongitude(),
                label
        );
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uriString));
        try {
            startActivity(mapIntent);
        } catch (ActivityNotFoundException e) {
            Snackbar.make(findViewById(R.id.main), R.string.msg_no_maps_app, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void showError(int messageResId) {
        layoutLoading.setVisibility(View.GONE);
        scrollContent.setVisibility(View.GONE);
        layoutError.setVisibility(View.VISIBLE);
        tvVenueError.setText(messageResId);
    }
}

