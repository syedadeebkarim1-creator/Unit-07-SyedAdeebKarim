package com.kilnstead.timer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class TimerInstrumentedTest {

    @Test
    public void initialUiDisplaysTitleAndLearnerIdPlaceholder() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                TextView title = activity.findViewById(R.id.tvHeaderTitle);
                TextView footer = activity.findViewById(R.id.tvLearnerIdFooter);
                TextView countdown = activity.findViewById(R.id.tvCountdownDisplay);
                assertEquals("KilnsteadTimer", title.getText().toString());
                assertEquals("Learner ID: UE-Edu-0001", footer.getText().toString());
                assertEquals("05:00", countdown.getText().toString());
            });
        }
    }

    @Test
    public void countdownStartPauseResumeResetAndInvalidInput() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                EditText minutes = activity.findViewById(R.id.etMinutes);
                EditText seconds = activity.findViewById(R.id.etSeconds);
                TextView error = activity.findViewById(R.id.tvCountdownError);
                TextView status = activity.findViewById(R.id.tvCountdownStatus);
                Button startPause = activity.findViewById(R.id.btnCountdownStartPause);
                Button reset = activity.findViewById(R.id.btnCountdownReset);

                // Invalid duration shows error.
                minutes.setText("0");
                seconds.setText("75");
                startPause.performClick();
                assertEquals(View.VISIBLE, error.getVisibility());

                // Preset 1 min clears error and updates display.
                activity.findViewById(R.id.btnPreset1m).performClick();
                assertEquals(View.GONE, error.getVisibility());
                assertEquals("01:00", ((TextView) activity.findViewById(R.id.tvCountdownDisplay)).getText().toString());

                // Start -> Running
                startPause.performClick();
                assertEquals(activity.getString(R.string.status_running), status.getText().toString());
                assertEquals(activity.getString(R.string.action_pause), startPause.getText().toString());
                assertFalse(minutes.isEnabled());

                // Pause -> Paused
                startPause.performClick();
                assertEquals(activity.getString(R.string.status_paused), status.getText().toString());
                assertEquals(activity.getString(R.string.action_resume), startPause.getText().toString());

                // Resume -> Running
                startPause.performClick();
                assertEquals(activity.getString(R.string.status_running), status.getText().toString());

                // Reset -> Ready
                reset.performClick();
                assertEquals(activity.getString(R.string.status_ready), status.getText().toString());
                assertEquals(activity.getString(R.string.action_start), startPause.getText().toString());
                assertEquals(0, activity.getCompletionAlertCount());
                assertFalse(activity.isCountdownAlertPlayed());
                assertTrue(minutes.isEnabled());
            });
        }
    }

    @Test
    public void completionAlertPlaysOnceOnFinishAndNotOnRecreate() throws InterruptedException {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                EditText minutes = activity.findViewById(R.id.etMinutes);
                EditText seconds = activity.findViewById(R.id.etSeconds);
                minutes.setText("0");
                seconds.setText("1");
                activity.findViewById(R.id.btnCountdownStartPause).performClick();
            });

            Thread.sleep(1600L);

            scenario.onActivity(activity -> {
                TextView status = activity.findViewById(R.id.tvCountdownStatus);
                assertEquals(activity.getString(R.string.status_finished), status.getText().toString());
                assertEquals(1, activity.getCompletionAlertCount());
                assertTrue(activity.isCountdownAlertPlayed());
            });

            // Recreating after completion must not replay the alert.
            scenario.recreate();

            scenario.onActivity(activity -> {
                TextView status = activity.findViewById(R.id.tvCountdownStatus);
                assertEquals(activity.getString(R.string.status_finished), status.getText().toString());
                assertEquals(0, activity.getCompletionAlertCount());
                assertTrue(activity.isCountdownAlertPlayed());
            });
        }
    }

    @Test
    public void chronometerAndCountdownSurviveRecreate() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.btnPreset1m).performClick();
                activity.findViewById(R.id.btnCountdownStartPause).performClick();
                activity.findViewById(R.id.btnChronoStartPause).performClick();
            });

            scenario.recreate();

            scenario.onActivity(activity -> {
                TextView countdownStatus = activity.findViewById(R.id.tvCountdownStatus);
                TextView chronoStatus = activity.findViewById(R.id.tvChronoStatus);
                Button chronoBtn = activity.findViewById(R.id.btnChronoStartPause);

                assertEquals(activity.getString(R.string.status_running), countdownStatus.getText().toString());
                assertEquals(activity.getString(R.string.status_running), chronoStatus.getText().toString());
                assertEquals(activity.getString(R.string.action_pause), chronoBtn.getText().toString());

                // Clean reset.
                activity.findViewById(R.id.btnCountdownReset).performClick();
                activity.findViewById(R.id.btnChronoReset).performClick();
                assertEquals(activity.getString(R.string.status_ready), countdownStatus.getText().toString());
                assertEquals(activity.getString(R.string.status_ready), chronoStatus.getText().toString());
            });
        }
    }
}

