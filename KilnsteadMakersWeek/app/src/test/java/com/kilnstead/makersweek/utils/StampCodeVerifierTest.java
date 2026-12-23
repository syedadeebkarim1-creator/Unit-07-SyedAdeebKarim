package com.kilnstead.makersweek.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class StampCodeVerifierTest {

    @Test
    public void normalizeCode_stripsWhitespaceAndUppercases() {
        assertEquals("KILN24", StampCodeVerifier.normalizeCode("  kiln 24 \t"));
        assertEquals("", StampCodeVerifier.normalizeCode(null));
        assertEquals("", StampCodeVerifier.normalizeCode("   "));
    }

    @Test
    public void verify_matchingCodeWithDifferentCaseAndSpaces_returnsTrue() {
        String salt = "sess_001";
        String expectedHash = StampCodeVerifier.hashCode("KILN-24", salt);
        assertEquals(64, expectedHash.length());
        assertTrue(StampCodeVerifier.verify("kiln-24", expectedHash, salt));
        assertTrue(StampCodeVerifier.verify("  KILN - 24 ", expectedHash, salt));
    }

    @Test
    public void verify_wrongCodeOrSalt_returnsFalse() {
        String hash = StampCodeVerifier.hashCode("WOOD-07", "salt_a");
        assertFalse(StampCodeVerifier.verify("WOOD-08", hash, "salt_a"));
        assertFalse(StampCodeVerifier.verify("WOOD-07", hash, "salt_b"));
        assertNotEquals(hash, StampCodeVerifier.hashCode("WOOD-07", "salt_b"));
    }

    @Test
    public void verify_blankOrMalformedInputs_returnsFalse() {
        String validHash = StampCodeVerifier.hashCode("CLAY-99", "salt_c");
        assertFalse(StampCodeVerifier.verify(null, validHash, "salt_c"));
        assertFalse(StampCodeVerifier.verify("   ", validHash, "salt_c"));
        assertFalse(StampCodeVerifier.verify("CLAY-99", null, "salt_c"));
        assertFalse(StampCodeVerifier.verify("CLAY-99", "not-hex", "salt_c"));
        assertFalse(StampCodeVerifier.verify("CLAY-99", "abcd", "salt_c"));
        assertFalse(StampCodeVerifier.verify("CLAY-99", validHash.substring(0, 63) + "z", "salt_c"));
    }
}

