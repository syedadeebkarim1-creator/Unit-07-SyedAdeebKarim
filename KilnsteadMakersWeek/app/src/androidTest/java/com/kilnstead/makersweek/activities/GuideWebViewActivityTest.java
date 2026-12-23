package com.kilnstead.makersweek.activities;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.utils.Constants;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.io.InputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class GuideWebViewActivityTest {

    private Context context;
    private String expectedLearnerId;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        expectedLearnerId = context.getString(R.string.learner_id);
    }

    @Test
    public void guideAssets_existAndAreReadable() throws IOException {
        assertAssetReadable(Constants.ASSET_GUIDE_VENUE);
        assertAssetReadable(Constants.ASSET_GUIDE_ACCESSIBILITY);
        assertAssetReadable("guides/guide_styles.css");
    }

    @Test
    public void venueGuideWithAnchor_launchesAndDisplaysLearnerId() {
        Intent intent = new Intent(context, GuideWebViewActivity.class);
        intent.putExtra(Constants.EXTRA_GUIDE_ASSET, Constants.ASSET_GUIDE_VENUE);
        intent.putExtra(Constants.EXTRA_GUIDE_ANCHOR, "sample_kiln_barn");
        intent.putExtra(Constants.EXTRA_GUIDE_TITLE, context.getString(R.string.title_venue_guide));

        try (ActivityScenario<GuideWebViewActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                assertEquals(View.GONE, activity.findViewById(R.id.layoutGuideError).getVisibility());
                assertEquals(View.VISIBLE, activity.findViewById(R.id.webViewGuide).getVisibility());
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }

    @Test
    public void accessibilityGuide_survivesRecreateSafely() {
        Intent intent = new Intent(context, GuideWebViewActivity.class);
        intent.putExtra(Constants.EXTRA_GUIDE_ASSET, Constants.ASSET_GUIDE_ACCESSIBILITY);

        try (ActivityScenario<GuideWebViewActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.recreate();
            scenario.onActivity(activity -> {
                assertEquals(View.GONE, activity.findViewById(R.id.layoutGuideError).getVisibility());
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }

    @Test
    public void missingOrUnsafeGuideExtras_showErrorStateWithoutCrashing() {
        assertShowsError(new Intent(context, GuideWebViewActivity.class));

        Intent traversal = new Intent(context, GuideWebViewActivity.class);
        traversal.putExtra(Constants.EXTRA_GUIDE_ASSET, "guides/../programme_seed.json");
        assertShowsError(traversal);

        Intent external = new Intent(context, GuideWebViewActivity.class);
        external.putExtra(Constants.EXTRA_GUIDE_ASSET, "https://evil.example/guide.html");
        assertShowsError(external);
    }

    private void assertShowsError(Intent intent) {
        try (ActivityScenario<GuideWebViewActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.layoutGuideError).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.webViewGuide).getVisibility());
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }

    private void assertAssetReadable(String path) throws IOException {
        try (InputStream is = context.getAssets().open(path)) {
            assertTrue("Expected non-empty asset: " + path, is.read() != -1);
        }
    }
}

