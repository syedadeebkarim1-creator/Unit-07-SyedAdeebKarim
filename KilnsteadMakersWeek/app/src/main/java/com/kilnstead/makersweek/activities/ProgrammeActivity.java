package com.kilnstead.makersweek.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.adapters.SessionAdapter;
import com.kilnstead.makersweek.database.ProgrammeRepository;
import com.kilnstead.makersweek.models.SessionListItem;
import com.kilnstead.makersweek.models.Venue;
import com.kilnstead.makersweek.utils.AppExecutors;
import com.kilnstead.makersweek.utils.Constants;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays the searchable, filterable festival programme backed by {@link RecyclerView}
 * and {@link ProgrammeRepository}. Supports ALL, SAVED, and VENUE filter modes.
 */
public class ProgrammeActivity extends BaseAppActivity {

    private static final String STATE_SEARCH = "state_search";
    private static final String STATE_DAY = "state_day";
    private static final String STATE_CATEGORY = "state_category";
    private static final String STATE_VENUE_ID = "state_venue_id";
    private static final String STATE_SAVED_ONLY = "state_saved_only";
    private static final String STATE_SHOW_CANCELLED = "state_show_cancelled";

    private ProgrammeRepository programmeRepository;
    private SessionAdapter adapter;

    private EditText etSearch;
    private Spinner spinnerDay;
    private Spinner spinnerCategory;
    private CheckBox cbSavedOnly;
    private CheckBox cbShowCancelled;
    private View layoutVenueBanner;
    private TextView tvVenueBanner;
    private RecyclerView rvSessions;
    private View layoutLoading;
    private View layoutEmpty;
    private TextView tvEmptyTitle;
    private TextView tvEmptyDesc;
    private View btnRetry;

    private String searchQuery = "";
    private String selectedDay = "";
    private String selectedCategory = "";
    private String venueFilterId = "";
    private boolean savedOnly = false;
    private boolean showCancelled = true;
    private boolean suppressSpinnerCallbacks = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_programme);
        applyStandardWindowInsets();

        programmeRepository = new ProgrammeRepository(this);

        if (savedInstanceState != null) {
            searchQuery = savedInstanceState.getString(STATE_SEARCH, "");
            selectedDay = savedInstanceState.getString(STATE_DAY, "");
            selectedCategory = savedInstanceState.getString(STATE_CATEGORY, "");
            venueFilterId = savedInstanceState.getString(STATE_VENUE_ID, "");
            savedOnly = savedInstanceState.getBoolean(STATE_SAVED_ONLY, false);
            showCancelled = savedInstanceState.getBoolean(STATE_SHOW_CANCELLED, prefsManager.isShowCancelled());
        } else {
            Intent intent = getIntent();
            String mode = intent.getStringExtra(Constants.EXTRA_FILTER_MODE);
            savedOnly = Constants.FILTER_MODE_SAVED.equals(mode);
            String extraDay = intent.getStringExtra(Constants.EXTRA_DAY);
            if (extraDay != null) {
                selectedDay = extraDay;
            }
            String extraVenue = intent.getStringExtra(Constants.EXTRA_VENUE_ID);
            if (extraVenue != null) {
                venueFilterId = extraVenue;
            }
            showCancelled = prefsManager.isShowCancelled();
        }

        int titleRes = savedOnly ? R.string.title_saved_schedule : R.string.title_programme;
        setupToolbar(R.id.toolbar, titleRes, true);

        bindViews();
        configureControls();
        loadFilterOptionsAndSessions();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            loadSessions();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SEARCH, searchQuery);
        outState.putString(STATE_DAY, selectedDay);
        outState.putString(STATE_CATEGORY, selectedCategory);
        outState.putString(STATE_VENUE_ID, venueFilterId);
        outState.putBoolean(STATE_SAVED_ONLY, savedOnly);
        outState.putBoolean(STATE_SHOW_CANCELLED, showCancelled);
    }

    private void bindViews() {
        etSearch = findViewById(R.id.etSearchProgramme);
        spinnerDay = findViewById(R.id.spinnerDay);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        cbSavedOnly = findViewById(R.id.cbSavedOnly);
        cbShowCancelled = findViewById(R.id.cbShowCancelled);
        layoutVenueBanner = findViewById(R.id.layoutVenueFilterBanner);
        tvVenueBanner = findViewById(R.id.tvVenueFilterBanner);
        rvSessions = findViewById(R.id.rvSessions);
        layoutLoading = findViewById(R.id.layoutProgrammeLoading);
        layoutEmpty = findViewById(R.id.layoutProgrammeEmpty);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptyDesc = findViewById(R.id.tvEmptyDesc);
        btnRetry = findViewById(R.id.btnProgrammeRetry);

        rvSessions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SessionAdapter(item -> {
            Intent intent = new Intent(this, SessionDetailActivity.class);
            intent.putExtra(Constants.EXTRA_SESSION_ID, item.getSession().getSessionId());
            startActivity(intent);
        });
        rvSessions.setAdapter(adapter);
    }

    private void configureControls() {
        etSearch.setText(searchQuery);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString() : "";
                loadSessions();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        cbSavedOnly.setChecked(savedOnly);
        cbSavedOnly.setOnCheckedChangeListener((buttonView, isChecked) -> {
            savedOnly = isChecked;
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle(savedOnly ? R.string.title_saved_schedule : R.string.title_programme);
            }
            loadSessions();
        });

        cbShowCancelled.setChecked(showCancelled);
        cbShowCancelled.setOnCheckedChangeListener((buttonView, isChecked) -> {
            showCancelled = isChecked;
            prefsManager.setShowCancelled(isChecked);
            loadSessions();
        });

        findViewById(R.id.btnClearVenueFilter).setOnClickListener(v -> {
            venueFilterId = "";
            layoutVenueBanner.setVisibility(View.GONE);
            loadSessions();
        });

        btnRetry.setOnClickListener(v -> loadFilterOptionsAndSessions());
    }

    private void loadFilterOptionsAndSessions() {
        showLoadingState();
        AppExecutors.runOnDbThread(() -> {
            try {
                List<String> days = programmeRepository.getDistinctDays();
                List<String> categories = programmeRepository.getDistinctCategories();
                Venue filteredVenue = venueFilterId.isEmpty()
                        ? null
                        : programmeRepository.getVenueById(venueFilterId);

                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    populateSpinner(spinnerDay, getString(R.string.filter_all_days), days, selectedDay, value -> {
                        selectedDay = value;
                        loadSessions();
                    });
                    populateSpinner(spinnerCategory, getString(R.string.filter_all_categories), categories, selectedCategory, value -> {
                        selectedCategory = value;
                        loadSessions();
                    });
                    if (filteredVenue != null) {
                        layoutVenueBanner.setVisibility(View.VISIBLE);
                        tvVenueBanner.setText(getString(R.string.filter_venue_banner, filteredVenue.getName()));
                    } else {
                        venueFilterId = "";
                        layoutVenueBanner.setVisibility(View.GONE);
                    }
                    loadSessions();
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (isUiActive()) {
                        showErrorState();
                    }
                });
            }
        });
    }

    private void loadSessions() {
        final String q = searchQuery;
        final String day = selectedDay;
        final String cat = selectedCategory;
        final String venueId = venueFilterId;
        final boolean saved = savedOnly;
        final boolean cancelled = showCancelled;

        AppExecutors.runOnDbThread(() -> {
            try {
                List<SessionListItem> items = programmeRepository.getSessionListItems(
                        q, day, cat, venueId, saved, cancelled, false
                );
                AppExecutors.runOnMainThread(() -> {
                    if (!isUiActive()) {
                        return;
                    }
                    layoutLoading.setVisibility(View.GONE);
                    btnRetry.setVisibility(View.GONE);
                    adapter.submitList(items);
                    if (items.isEmpty()) {
                        rvSessions.setVisibility(View.GONE);
                        layoutEmpty.setVisibility(View.VISIBLE);
                        tvEmptyTitle.setText(R.string.empty_programme_title);
                        tvEmptyDesc.setText(saved ? R.string.empty_saved_desc : R.string.empty_programme_desc);
                    } else {
                        layoutEmpty.setVisibility(View.GONE);
                        rvSessions.setVisibility(View.VISIBLE);
                    }
                });
            } catch (RuntimeException e) {
                AppExecutors.runOnMainThread(() -> {
                    if (isUiActive()) {
                        showErrorState();
                    }
                });
            }
        });
    }

    private void populateSpinner(
            Spinner spinner,
            String allLabel,
            List<String> values,
            String currentSelection,
            FilterSelectionListener listener
    ) {
        List<String> options = new ArrayList<>();
        options.add(allLabel);
        options.addAll(values);

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                options
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        suppressSpinnerCallbacks = true;
        spinner.setAdapter(spinnerAdapter);
        int selectedIndex = 0;
        if (!currentSelection.isEmpty()) {
            int found = options.indexOf(currentSelection);
            if (found >= 0) {
                selectedIndex = found;
            }
        }
        spinner.setSelection(selectedIndex, false);
        suppressSpinnerCallbacks = false;

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressSpinnerCallbacks) {
                    return;
                }
                listener.onSelected(position == 0 ? "" : options.get(position));
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                if (!suppressSpinnerCallbacks) {
                    listener.onSelected("");
                }
            }
        });
    }

    private void showLoadingState() {
        layoutLoading.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        rvSessions.setVisibility(View.GONE);
        btnRetry.setVisibility(View.GONE);
    }

    private void showErrorState() {
        layoutLoading.setVisibility(View.GONE);
        rvSessions.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.VISIBLE);
        tvEmptyTitle.setText(R.string.error_generic_load);
        tvEmptyDesc.setText(R.string.empty_programme_desc);
        btnRetry.setVisibility(View.VISIBLE);
    }

    private interface FilterSelectionListener {
        void onSelected(String value);
    }
}

