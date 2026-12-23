package com.kilnstead.jsonreader;

import android.content.Context;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

@RunWith(AndroidJUnit4.class)
public class JsonReaderInstrumentedTest {

    @Test
    public void parse_bundledSyntheticAsset_has24SessionsAcross4DaysAnd4Venues() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String json = readAsset(context, MainActivity.ASSET_PROGRAMME_UPDATE);

        ProgrammeUpdate update = ProgrammeJsonParser.parse(json);
        assertEquals("Kilnstead Makers Week (Synthetic Test Data)", update.getFestival());
        assertEquals("1.0-synthetic", update.getVersion());
        assertEquals("2026-10-12T08:00:00Z", update.getUpdated());
        assertTrue("Expected at least 24 sessions", update.getSessions().size() >= 24);
        assertEquals(24, update.getSessions().size());

        Set<String> venues = new HashSet<>();
        Set<String> days = new HashSet<>();
        for (ProgrammeSession s : update.getSessions()) {
            assertFalse(s.getId().isEmpty());
            assertFalse(s.getTitle().isEmpty());
            assertFalse(s.getMaker().isEmpty());
            assertFalse(s.getVenue().isEmpty());
            assertFalse(s.getStart().isEmpty());
            assertTrue(s.getMinutes() > 0);
            assertFalse(s.getLang().isEmpty());
            assertTrue(s.getSeats() >= 0);
            assertFalse(s.getStampCode().isEmpty());
            assertFalse(s.getAccess().isEmpty());
            venues.add(s.getVenue());
            days.add(s.getStart().substring(0, 10));
        }

        assertEquals(4, venues.size());
        assertTrue(venues.contains("V1"));
        assertTrue(venues.contains("V2"));
        assertTrue(venues.contains("V3"));
        assertTrue(venues.contains("V4"));
        assertEquals(4, days.size());
    }

    @Test
    public void parse_invalidMalformedOrMissingFields_throwParseException() {
        assertThrowsParseError(null);
        assertThrowsParseError("   ");
        assertThrowsParseError("{broken json");

        // Missing root field
        assertThrowsParseError("{\"festival\":\"F\",\"version\":\"1.0\",\"sessions\":[]}");

        // Invalid venue
        assertThrowsParseError("{\"festival\":\"F\",\"version\":\"1\",\"updated\":\"2026-10-12T08:00:00Z\","
                + "\"sessions\":[{\"id\":\"S1\",\"title\":\"T\",\"maker\":\"M\",\"venue\":\"V9\","
                + "\"start\":\"2026-10-12T09:00:00Z\",\"minutes\":60,\"lang\":\"EN\",\"seats\":10,"
                + "\"stampCode\":\"CODE\",\"access\":\"Step-free\"}]}");

        // Missing session field (access)
        assertThrowsParseError("{\"festival\":\"F\",\"version\":\"1\",\"updated\":\"2026-10-12T08:00:00Z\","
                + "\"sessions\":[{\"id\":\"S1\",\"title\":\"T\",\"maker\":\"M\",\"venue\":\"V1\","
                + "\"start\":\"2026-10-12T09:00:00Z\",\"minutes\":60,\"lang\":\"EN\",\"seats\":10,"
                + "\"stampCode\":\"CODE\"}]}");

        // Negative seats
        assertThrowsParseError("{\"festival\":\"F\",\"version\":\"1\",\"updated\":\"2026-10-12T08:00:00Z\","
                + "\"sessions\":[{\"id\":\"S1\",\"title\":\"T\",\"maker\":\"M\",\"venue\":\"V1\","
                + "\"start\":\"2026-10-12T09:00:00Z\",\"minutes\":60,\"lang\":\"EN\",\"seats\":-1,"
                + "\"stampCode\":\"CODE\",\"access\":\"Step-free\"}]}");

        // Zero minutes
        assertThrowsParseError("{\"festival\":\"F\",\"version\":\"1\",\"updated\":\"2026-10-12T08:00:00Z\","
                + "\"sessions\":[{\"id\":\"S1\",\"title\":\"T\",\"maker\":\"M\",\"venue\":\"V1\","
                + "\"start\":\"2026-10-12T09:00:00Z\",\"minutes\":0,\"lang\":\"EN\",\"seats\":5,"
                + "\"stampCode\":\"CODE\",\"access\":\"Step-free\"}]}");
    }

    @Test
    public void mainActivity_loads24SessionsAndShowsErrorOnInvalidJson() throws InterruptedException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String expectedLearnerId = context.getString(R.string.learner_id);

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            // Allow background ExecutorService thread to finish parsing & posting to main thread.
            Thread.sleep(600L);

            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.cardMetadata).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.layoutError).getVisibility());
                ListView list = activity.findViewById(R.id.listSessions);
                assertEquals(24, list.getAdapter().getCount());
                assertEquals(expectedLearnerId, ((TextView) activity.findViewById(R.id.tvLearnerId)).getText().toString());
            });

            // Trigger invalid JSON test button
            scenario.onActivity(activity -> activity.findViewById(R.id.btnTestInvalid).performClick());
            Thread.sleep(400L);

            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.layoutError).getVisibility());
                assertEquals(View.GONE, activity.findViewById(R.id.cardMetadata).getVisibility());
            });

            // Recreate should recover cleanly
            scenario.recreate();
            Thread.sleep(600L);

            scenario.onActivity(activity -> {
                assertEquals(View.VISIBLE, activity.findViewById(R.id.cardMetadata).getVisibility());
                ListView list = activity.findViewById(R.id.listSessions);
                assertEquals(24, list.getAdapter().getCount());
            });
        }
    }

    private void assertThrowsParseError(String json) {
        try {
            ProgrammeJsonParser.parse(json);
            fail("Expected ProgrammeParseException for: " + json);
        } catch (ProgrammeJsonParser.ProgrammeParseException expected) {
            assertNotNull(expected.getMessage());
        }
    }

    private String readAsset(Context context, String assetPath) throws IOException {
        try (InputStream is = context.getAssets().open(assetPath);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = is.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}

