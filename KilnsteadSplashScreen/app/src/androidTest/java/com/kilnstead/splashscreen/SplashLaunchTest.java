package com.kilnstead.splashscreen;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class SplashLaunchTest {

    @Test
    public void splashActivity_displaysBrandingAndTransitionsToMainWithoutBackStack() {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Context context = instrumentation.getTargetContext();

        Instrumentation.ActivityMonitor mainMonitor =
                instrumentation.addMonitor(MainActivity.class.getName(), null, false);

        Intent launchIntent = new Intent(context, SplashActivity.class);
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity splash = instrumentation.startActivitySync(launchIntent);
        assertNotNull(splash);

        instrumentation.runOnMainSync(() -> {
            TextView title = splash.findViewById(R.id.tvSplashTitle);
            TextView learner = splash.findViewById(R.id.tvSplashLearnerId);
            assertNotNull(title);
            assertNotNull(learner);
            assertEquals(context.getString(R.string.app_name), title.getText().toString());
            assertEquals(context.getString(R.string.learner_id), learner.getText().toString());
        });

        // Wait for automatic transition after 2 seconds (generous timeout for emulator).
        Activity main = instrumentation.waitForMonitorWithTimeout(mainMonitor, 6_000L);
        instrumentation.removeMonitor(mainMonitor);
        assertNotNull("Expected SplashActivity to navigate to MainActivity", main);

        // Give finish() a brief moment to complete on SplashActivity.
        instrumentation.waitForIdleSync();
        assertTrue("SplashActivity should be finished and removed from back stack", splash.isFinishing() || splash.isDestroyed());

        instrumentation.runOnMainSync(() -> {
            TextView welcome = main.findViewById(R.id.tvMainWelcome);
            TextView learner = main.findViewById(R.id.tvMainLearnerId);
            assertNotNull(welcome);
            assertNotNull(learner);
            assertEquals(context.getString(R.string.main_welcome_title), welcome.getText().toString());
            assertEquals(context.getString(R.string.learner_id), learner.getText().toString());
        });

        main.finish();
    }

    @Test
    public void mainActivity_survivesRecreateSafely() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.recreate();
            scenario.onActivity(activity -> {
                TextView welcome = activity.findViewById(R.id.tvMainWelcome);
                TextView learner = activity.findViewById(R.id.tvMainLearnerId);
                assertNotNull(welcome);
                assertNotNull(learner);
                assertEquals(context.getString(R.string.learner_id), learner.getText().toString());
            });
        }
    }
}

