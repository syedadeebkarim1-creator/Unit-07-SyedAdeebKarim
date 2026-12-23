package com.kilnstead.makersweek.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.adapters.VenueAdapter;
import com.kilnstead.makersweek.database.ProgrammeRepository;
import com.kilnstead.makersweek.models.VenueSummary;
import com.kilnstead.makersweek.utils.AppExecutors;
import com.kilnstead.makersweek.utils.Constants;

import java.util.List;

/**
 * Displays the studios and venues directory using {@link RecyclerView} and {@link VenueAdapter}.
 */
public class VenuesActivity extends BaseAppActivity {

    private ProgrammeRepository programmeRepository;
    private VenueAdapter adapter;

    private RecyclerView rvVenues;
    private View layoutLoading;
    private View layoutEmpty;
    private TextView tvEmptyTitle;
    private TextView tvEmptyDesc;
    private View btnRetry;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_venues);
        applyStandardWindowInsets();
        setupToolbar(R.id.toolbar, R.string.title_venues, true);

        programmeRepository = new ProgrammeRepository(this);

        rvVenues = findViewById(R.id.rvVenues);
        layoutLoading = findViewById(R.id.layoutVenuesLoading);
        layoutEmpty = findViewById(R.id.layoutVenuesEmpty);
        tvEmptyTitle = findViewById(R.id.tvVenuesEmptyTitle);
        tvEmptyDesc = findViewById(R.id.tvVenuesEmptyDesc);
        btnRetry = findViewById(R.id.btnVenuesRetry);

        rvVenues.setLayoutManager(new LinearLayoutManager(this));
        adapter = new VenueAdapter(summary -> {
            Intent intent = new Intent(this, VenueDetailActivity.class);
            intent.putExtra(Constants.EXTRA_VENUE_ID, summary.getVenue().getVenueId());
            startActivity(intent);
        });
        rvVenues.setAdapter(adapter);

        btnRetry.setOnClickListener(v -> loadVenues());
        findViewById(R.id.btnVenuesGuide).setOnClickListener(v -> openGuide(
                Constants.ASSET_GUIDE_VENUE,
                R.string.title_venue_guide
        ));
        findViewById(R.id.btnVenuesAccessibilityGuide).setOnClickListener(v -> openGuide(
                Constants.ASSET_GUIDE_ACCESSIBILITY,
                R.string.title_accessibility_guide
        ));
        loadVenues();
    }

    private void openGuide(String assetPath, int titleResId) {
        Intent intent = new Intent(this, GuideWebViewActivity.class);
        intent.putExtra(Constants.EXTRA_GUIDE_ASSET, assetPath);
        intent.putExtra(Constants.EXTRA_GUIDE_TITLE, getString(titleResId));
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null && adapter.getItemCount() > 0) {
            loadVenues();
        }
    }

    private void loadVenues() {
        layoutLoading.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        rvVenues.setVisibility(View.GONE);
        btnRetry.setVisibility(View.GONE);

        AppExecutors.runOnDbThread(() -> {
            try {
                List<VenueSummary> summaries = programmeRepository.getVenueSummaries(false);
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    layoutLoading.setVisibility(View.GONE);
                    adapter.submitList(summaries);
                    if (summaries.isEmpty()) {
                        rvVenues.setVisibility(View.GONE);
                        layoutEmpty.setVisibility(View.VISIBLE);
                        tvEmptyTitle.setText(R.string.empty_venues_title);
                        tvEmptyDesc.setText(R.string.empty_venues_desc);
                    } else {
                        layoutEmpty.setVisibility(View.GONE);
                        rvVenues.setVisibility(View.VISIBLE);
                    }
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    layoutLoading.setVisibility(View.GONE);
                    rvVenues.setVisibility(View.GONE);
                    layoutEmpty.setVisibility(View.VISIBLE);
                    tvEmptyTitle.setText(R.string.error_generic_load);
                    tvEmptyDesc.setText(R.string.empty_venues_desc);
                    btnRetry.setVisibility(View.VISIBLE);
                });
            }
        });
    }
}

