package com.kilnstead.makersweek.utils;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.kilnstead.makersweek.models.Session;
import com.kilnstead.makersweek.models.Venue;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Instrumented tests for {@link ProgrammeJsonParser} executed against Android's built-in
 * {@code org.json} runtime (avoids adding an external {@code org.json:json} test dependency).
 *
 * <p><strong>Sample test studio codes (for {@code assets/programme_seed.json} ONLY):</strong></p>
 * <ul>
 *     <li>{@code sample_sess_001}: {@code SAMPLE-KILN-01} (salt: {@code kiln_salt_01})</li>
 *     <li>{@code sample_sess_002}: {@code SAMPLE-KILN-01} (salt: {@code kiln_salt_02})</li>
 *     <li>{@code sample_sess_003}: {@code SAMPLE-WOOD-02} (salt: {@code wood_salt_01})</li>
 *     <li>{@code sample_sess_004}: {@code SAMPLE-TEXT-03} (salt: {@code text_salt_01})</li>
 *     <li>{@code sample_sess_005}: {@code SAMPLE-TALK-04} (salt: {@code talk_salt_01})</li>
 *     <li>{@code sample_sess_006}: {@code SAMPLE-CLAY-05} (salt: {@code clay_salt_01})</li>
 * </ul>
 */
@RunWith(AndroidJUnit4.class)
public class ProgrammeJsonParserInstrumentedTest {

    private static final long TEST_NOW_UTC = 1_760_000_000_000L;

    @Test
    public void parse_bundledSeedAsset_succeedsAndVerifiesSampleStampCodes() throws Exception {
        String json = readAsset(Constants.ASSET_PROGRAMME_SEED);
        ProgrammeJsonParser.ParsedProgramme parsed = ProgrammeJsonParser.parse(json, TEST_NOW_UTC);

        assertEquals(1, parsed.getSchemaVersion());
        assertEquals("sample-seed-1.0", parsed.getProgrammeVersion());
        assertTrue(parsed.isSampleData());
        assertEquals(4, parsed.getVenues().size());
        assertEquals(6, parsed.getSessions().size());

        Map<String, String> expectedTestCodes = new HashMap<>();
        expectedTestCodes.put("sample_sess_001", "SAMPLE-KILN-01");
        expectedTestCodes.put("sample_sess_002", "SAMPLE-KILN-01");
        expectedTestCodes.put("sample_sess_003", "SAMPLE-WOOD-02");
        expectedTestCodes.put("sample_sess_004", "SAMPLE-TEXT-03");
        expectedTestCodes.put("sample_sess_005", "SAMPLE-TALK-04");
        expectedTestCodes.put("sample_sess_006", "SAMPLE-CLAY-05");

        for (Session session : parsed.getSessions()) {
            assertTrue("Missing stamp hash for " + session.getSessionId(), session.hasStampCode());
            String code = expectedTestCodes.get(session.getSessionId());
            assertNotNull("Unexpected session id " + session.getSessionId(), code);
            assertTrue(
                    "Hash mismatch for " + session.getSessionId(),
                    StampCodeVerifier.verify(code, session.getStampCodeHash(), session.getStampCodeSalt())
            );
            assertFalse(
                    "Wrong code should fail for " + session.getSessionId(),
                    StampCodeVerifier.verify("WRONG-CODE", session.getStampCodeHash(), session.getStampCodeSalt())
            );
            assertEquals(TEST_NOW_UTC, session.getUpdatedAtUtc());
        }

        Venue firstVenue = parsed.getVenues().get(0);
        assertEquals("sample_kiln_barn", firstVenue.getVenueId());
        assertFalse(firstVenue.hasCoordinates());
    }

    @Test
    public void parse_blankOrMalformedJson_throws() {
        assertThrowsParseError(null);
        assertThrowsParseError("   ");
        assertThrowsParseError("{not valid json");
    }

    @Test
    public void parse_unsupportedSchemaVersion_throws() {
        String json = "{\"schema_version\":2,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        assertThrowsParseError(json);
    }

    @Test
    public void parse_missingVenueForeignKey_throws() {
        String json = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"unknown_venue\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        assertThrowsParseError(json);
    }

    @Test
    public void parse_invertedTimes_throws() {
        String json = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T11:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        assertThrowsParseError(json);
    }

    @Test
    public void parse_invalidStatusAndBadStampHash_throws() {
        String badStatus = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\","
                + "\"status\":\"MAYBE\"}]}";
        assertThrowsParseError(badStatus);

        String badHash = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\","
                + "\"stamp_code_hash\":\"short\"}]}";
        assertThrowsParseError(badHash);
    }

    @Test
    public void parse_halfSpecifiedCoordinates_throws() {
        String json = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\",\"latitude\":51.5}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        assertThrowsParseError(json);
    }

    @Test
    public void parse_duplicateIds_throws() {
        String dupVenue = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"A\",\"zone\":\"Z\"},"
                + "{\"venue_id\":\"v1\",\"name\":\"B\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        assertThrowsParseError(dupVenue);
    }

    @Test
    public void parse_validCoordinatesAndOptionalDefaults_succeeds() throws Exception {
        String json = "{\"schema_version\":1,\"programme_version\":\"2.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"Studio\",\"zone\":\"North\","
                + "\"latitude\":52.2053,\"longitude\":0.1218}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"Talk\","
                + "\"maker_name\":\"Maker\",\"category\":\"Talk\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        ProgrammeJsonParser.ParsedProgramme parsed = ProgrammeJsonParser.parse(json, TEST_NOW_UTC);
        assertFalse(parsed.isSampleData());
        assertTrue(parsed.getVenues().get(0).hasCoordinates());
        assertEquals(Constants.SESSION_STATUS_SCHEDULED, parsed.getSessions().get(0).getStatus());
        assertFalse(parsed.getSessions().get(0).hasStampCode());
    }

    @Test
    public void parse_hardeningRejectsWrongTypesUnsafeGuidePathsUnpairedSaltAndFloatVersion() {
        String wrongStatusType = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\","
                + "\"status\":123}]}";
        assertThrowsParseError(wrongStatusType);

        String wrongHashType = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\","
                + "\"stamp_code_hash\":12345}]}";
        assertThrowsParseError(wrongHashType);

        String floatVersion = "{\"schema_version\":1.0,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        assertThrowsParseError(floatVersion);

        String unsafeGuide = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\","
                + "\"guide_asset_path\":\"guides/../secret.html\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        assertThrowsParseError(unsafeGuide);

        String externalGuide = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\","
                + "\"guide_asset_path\":\"https://evil.example/a.html\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\"}]}";
        assertThrowsParseError(externalGuide);

        String orphanSalt = "{\"schema_version\":1,\"programme_version\":\"1.0\","
                + "\"venues\":[{\"venue_id\":\"v1\",\"name\":\"V\",\"zone\":\"Z\"}],"
                + "\"sessions\":[{\"session_id\":\"s1\",\"venue_id\":\"v1\",\"title\":\"T\","
                + "\"maker_name\":\"M\",\"category\":\"C\",\"day_label\":\"Day 1\","
                + "\"start_time_utc\":\"2026-10-12T09:00:00Z\",\"end_time_utc\":\"2026-10-12T10:00:00Z\","
                + "\"stamp_code_salt\":\"only_salt\"}]}";
        assertThrowsParseError(orphanSalt);
    }

    private void assertThrowsParseError(String json) {
        try {
            ProgrammeJsonParser.parse(json, TEST_NOW_UTC);
            fail("Expected ProgrammeParseException for input: " + json);
        } catch (ProgrammeJsonParser.ProgrammeParseException expected) {
            assertNotNull(expected.getMessage());
        }
    }

    private String readAsset(String assetPath) throws IOException {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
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

