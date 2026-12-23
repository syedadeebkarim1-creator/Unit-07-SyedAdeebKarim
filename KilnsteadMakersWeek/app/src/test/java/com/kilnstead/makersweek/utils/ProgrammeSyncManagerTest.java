package com.kilnstead.makersweek.utils;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

public class ProgrammeSyncManagerTest {

    @Test
    public void validateHttpsUrl_acceptsHttpsAndRejectsEmptyHttpOrMalformed() {
        assertNull(ProgrammeSyncManager.validateHttpsUrl(null));
        assertNull(ProgrammeSyncManager.validateHttpsUrl(""));
        assertNull(ProgrammeSyncManager.validateHttpsUrl("   "));
        assertNull(ProgrammeSyncManager.validateHttpsUrl("http://example.com/programme.json"));
        assertNull(ProgrammeSyncManager.validateHttpsUrl("ftp://example.com/programme.json"));
        assertNull(ProgrammeSyncManager.validateHttpsUrl("not a url"));

        URL valid = ProgrammeSyncManager.validateHttpsUrl("https://example.com/programme.json");
        assertNotNull(valid);
        assertEquals("https", valid.getProtocol());
        assertEquals("example.com", valid.getHost());
    }

    @Test
    public void readLimitedUtf8_readsWithinLimitAndRejectsOversizedPayload() throws Exception {
        byte[] smallBytes = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
        String result = ProgrammeSyncManager.readLimitedUtf8(
                new ByteArrayInputStream(smallBytes),
                smallBytes.length
        );
        assertEquals("{\"ok\":true}", result);

        try {
            ProgrammeSyncManager.readLimitedUtf8(
                    new ByteArrayInputStream(smallBytes),
                    smallBytes.length - 1
            );
            fail("Expected PayloadTooLargeException");
        } catch (ProgrammeSyncManager.PayloadTooLargeException expected) {
            assertNotNull(expected.getMessage());
        }
    }
}

