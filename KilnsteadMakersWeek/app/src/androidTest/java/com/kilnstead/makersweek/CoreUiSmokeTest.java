package com.kilnstead.makersweek;

import android.content.Context;
import android.content.Intent;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.kilnstead.makersweek.activities.AboutActivity;
import com.kilnstead.makersweek.activities.PassportActivity;
import com.kilnstead.makersweek.activities.ProgrammeActivity;
import com.kilnstead.makersweek.activities.SessionDetailActivity;
import com.kilnstead.makersweek.activities.SettingsSyncActivity;
import com.kilnstead.makersweek.activities.VenueDetailActivity;
import com.kilnstead.makersweek.activities.VenuesActivity;
import com.kilnstead.makersweek.database.ProgrammeRepository;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.PrefsManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * Smoke test verifying that all core UI Activities launch cleanly and render the shared
 * learner ID footer resource ({@code @string/learner_id}).
 */
@RunWith(AndroidJUnit4.class)
public class CoreUiSmokeTest {

    private Context context;
    private String expectedLearnerId;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        expectedLearnerId = context.getString(R.string.learner_id);
        new ProgrammeRepository(context).seedFromAssetsIfNeeded(
                context,
                new PrefsManager(context),
                System.currentTimeMillis()
        );
    }

    @Test
    public void allCoreActivities_launchAndDisplayLearnerIdFooter() {
        assertFooterLearnerId(new Intent(context, MainActivity.class));
        assertFooterLearnerId(new Intent(context, ProgrammeActivity.class));
        assertFooterLearnerId(new Intent(context, VenuesActivity.class));
        assertFooterLearnerId(new Intent(context, PassportActivity.class));
        assertFooterLearnerId(new Intent(context, SettingsSyncActivity.class));
        assertFooterLearnerId(new Intent(context, AboutActivity.class));

        Intent sessionIntent = new Intent(context, SessionDetailActivity.class);
        sessionIntent.putExtra(Constants.EXTRA_SESSION_ID, "sample_sess_001");
        assertFooterLearnerId(sessionIntent);

        Intent venueIntent = new Intent(context, VenueDetailActivity.class);
        venueIntent.putExtra(Constants.EXTRA_VENUE_ID, "sample_kiln_barn");
        assertFooterLearnerId(venueIntent);
    }

    @Test
    public void detailActivities_missingExtras_renderErrorStateWithoutCrashing() {
        assertFooterLearnerId(new Intent(context, SessionDetailActivity.class));
        assertFooterLearnerId(new Intent(context, VenueDetailActivity.class));
    }

    @Test
    public void sessionDetailActivity_recreateHandlesLifecycleSafely() {
        Intent sessionIntent = new Intent(context, SessionDetailActivity.class);
        sessionIntent.putExtra(Constants.EXTRA_SESSION_ID, "sample_sess_001");
        try (ActivityScenario<SessionDetailActivity> scenario = ActivityScenario.launch(sessionIntent)) {
            scenario.recreate();
            scenario.onActivity(activity -> {
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }

    @Test
    public void programmeActivity_recreatePreservesControlsAndLearnerId() {
        Intent programmeIntent = new Intent(context, ProgrammeActivity.class);
        try (ActivityScenario<ProgrammeActivity> scenario = ActivityScenario.launch(programmeIntent)) {
            scenario.recreate();
            scenario.onActivity(activity -> {
                assertNotNull(activity.findViewById(R.id.etSearchProgramme));
                assertNotNull(activity.findViewById(R.id.cbSavedOnly));
                assertNotNull(activity.findViewById(R.id.cbShowCancelled));
                assertNotNull(activity.findViewById(R.id.rvSessions));
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }

    @Test
    public void passportActivity_recreateShowsFiltersAndLearnerId() {
        Intent passportIntent = new Intent(context, PassportActivity.class);
        try (ActivityScenario<PassportActivity> scenario = ActivityScenario.launch(passportIntent)) {
            scenario.recreate();
            scenario.onActivity(activity -> {
                assertNotNull(activity.findViewById(R.id.togglePassportFilter));
                assertNotNull(activity.findViewById(R.id.btnFilterAll));
                assertNotNull(activity.findViewById(R.id.btnFilterStamped));
                assertNotNull(activity.findViewById(R.id.btnFilterBookmarked));
                assertNotNull(activity.findViewById(R.id.btnExportPassport));
                assertNotNull(activity.findViewById(R.id.btnSharePassport));
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }

    @Test
    public void settingsSyncActivity_recreateShowsControlsAndLearnerId() {
        Intent settingsIntent = new Intent(context, SettingsSyncActivity.class);
        try (ActivityScenario<SettingsSyncActivity> scenario = ActivityScenario.launch(settingsIntent)) {
            scenario.recreate();
            scenario.onActivity(activity -> {
                assertNotNull(activity.findViewById(R.id.etVisitorName));
                assertNotNull(activity.findViewById(R.id.etVisitorEmail));
                assertNotNull(activity.findViewById(R.id.etPassportGoal));
                assertNotNull(activity.findViewById(R.id.rgThemeMode));
                assertNotNull(activity.findViewById(R.id.switchWifiOnly));
                assertNotNull(activity.findViewById(R.id.btnCheckUpdates));
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }

    private void assertFooterLearnerId(Intent intent) {
        try (ActivityScenario<?> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull("Missing tvLearnerId on " + activity.getClass().getSimpleName(), footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }
}

