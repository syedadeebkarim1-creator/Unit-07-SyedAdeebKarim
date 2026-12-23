package com.kilnstead.layoutlab;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TableLayout;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@RunWith(AndroidJUnit4.class)
public class LayoutLabInstrumentedTest {

    private Context context;
    private String expectedLearnerId;
    private String expectedWorkshopTitle;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        expectedLearnerId = context.getString(R.string.learner_id);
        expectedWorkshopTitle = context.getString(R.string.workshop_title);
    }

    @Test
    public void mainActivity_showsAllFiveButtonsAndLearnerId() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertNotNull(activity.findViewById(R.id.btnLinear));
                assertNotNull(activity.findViewById(R.id.btnRelative));
                assertNotNull(activity.findViewById(R.id.btnTable));
                assertNotNull(activity.findViewById(R.id.btnFrame));
                assertNotNull(activity.findViewById(R.id.btnConstraint));
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(footer);
                assertEquals(expectedLearnerId, footer.getText().toString());
            });
        }
    }

    @Test
    public void allFiveLayouts_useGenuineRootClassAndIdenticalContent() {
        assertDemoLayout(LayoutDemoActivity.TYPE_LINEAR, LinearLayout.class);
        assertDemoLayout(LayoutDemoActivity.TYPE_RELATIVE, RelativeLayout.class);
        assertDemoLayout(LayoutDemoActivity.TYPE_TABLE, TableLayout.class);
        assertDemoLayout(LayoutDemoActivity.TYPE_FRAME, FrameLayout.class);
        assertDemoLayout(LayoutDemoActivity.TYPE_CONSTRAINT, ConstraintLayout.class);
    }

    private void assertDemoLayout(String layoutType, Class<? extends View> expectedRootClass) {
        Intent intent = new Intent(context, LayoutDemoActivity.class);
        intent.putExtra(LayoutDemoActivity.EXTRA_LAYOUT_TYPE, layoutType);

        try (ActivityScenario<LayoutDemoActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.recreate();
            scenario.onActivity(activity -> {
                View root = activity.findViewById(R.id.demoRoot);
                assertNotNull("Missing demoRoot for " + layoutType, root);
                assertEquals("Unexpected root class for " + layoutType, expectedRootClass, root.getClass());

                TextView title = activity.findViewById(R.id.tvWorkshopTitle);
                TextView footer = activity.findViewById(R.id.tvLearnerId);
                assertNotNull(title);
                assertNotNull(footer);
                assertEquals(expectedWorkshopTitle, title.getText().toString());
                assertEquals(expectedLearnerId, footer.getText().toString());
                assertNotNull(activity.findViewById(R.id.btnSave));
                assertNotNull(activity.findViewById(R.id.btnBack));
            });
        }
    }
}

