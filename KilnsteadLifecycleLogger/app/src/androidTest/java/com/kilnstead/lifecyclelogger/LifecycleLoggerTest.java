package com.kilnstead.lifecyclelogger;

import android.content.Context;
import android.widget.TextView;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class LifecycleLoggerTest {

    @Test
    public void counterAndLog_surviveRotationAndLogAllRotationCallbacks() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String expectedLearnerId = context.getString(R.string.learner_id);

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.btnIncrement).performClick();
                activity.findViewById(R.id.btnIncrement).performClick();
                activity.findViewById(R.id.btnIncrement).performClick();
                TextView tvCounter = activity.findViewById(R.id.tvCounter);
                assertEquals("3", tvCounter.getText().toString());
            });

            // Simulate rotation / Activity recreation.
            scenario.recreate();

            scenario.onActivity(activity -> {
                TextView tvCounter = activity.findViewById(R.id.tvCounter);
                TextView tvLog = activity.findViewById(R.id.tvLifecycleLog);
                TextView tvLearner = activity.findViewById(R.id.tvLearnerId);

                assertEquals("3", tvCounter.getText().toString());
                assertEquals(expectedLearnerId, tvLearner.getText().toString());

                String logText = tvLog.getText().toString();
                assertTrue("Expected onCreate", logText.contains("onCreate"));
                assertTrue("Expected onStart", logText.contains("onStart"));
                assertTrue("Expected onResume", logText.contains("onResume"));
                assertTrue("Expected onPause", logText.contains("onPause"));
                assertTrue("Expected onStop", logText.contains("onStop"));
                assertTrue("Expected onSaveInstanceState", logText.contains("onSaveInstanceState"));
                assertTrue("Expected savedState=true after recreate", logText.contains("savedState=true"));
                assertTrue("Expected counter=3 in recreated onCreate", logText.contains("counter=3"));
            });
        }
    }

    @Test
    public void backgroundAndReturn_logsPauseStopRestartStartResumeWithoutAssumingDestroy() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.moveToState(Lifecycle.State.CREATED);
            scenario.moveToState(Lifecycle.State.RESUMED);

            scenario.onActivity(activity -> {
                TextView tvLog = activity.findViewById(R.id.tvLifecycleLog);
                assertNotNull(tvLog);
                String logText = tvLog.getText().toString();
                assertTrue("Expected onPause on background", logText.contains("onPause"));
                assertTrue("Expected onStop on background", logText.contains("onStop"));
                assertTrue("Expected onRestart on return", logText.contains("onRestart"));
                assertTrue("Expected onStart on return", logText.contains("onStart"));
                assertTrue("Expected onResume on return", logText.contains("onResume"));
            });
        }
    }

    @Test
    public void resetAndClearButtons_workCorrectly() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.btnIncrement).performClick();
                activity.findViewById(R.id.btnReset).performClick();
                assertEquals("0", ((TextView) activity.findViewById(R.id.tvCounter)).getText().toString());

                activity.findViewById(R.id.btnClearLog).performClick();
                assertEquals(
                        activity.getString(R.string.log_empty),
                        ((TextView) activity.findViewById(R.id.tvLifecycleLog)).getText().toString()
                );
            });
        }
    }
}

