package com.kilnstead.makersweek.utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/**
 * Offline studio/maker code verifier using salted SHA-256 hashing.
 *
 * <p><strong>Security limitation:</strong> Local hash verification is intended for offline
 * event demonstration and coursework anti-casual-tap flows. It is <em>not</em> tamper-proof
 * server authentication because hashes stored on-device or inside bundled assets can be
 * inspected. Production security requires server-side validation.</p>
 */
public final class StampCodeVerifier {

    private static final String HASH_ALGORITHM = "SHA-256";
    private static final char[] HEX_DIGITS = "0123456789abcdef".toCharArray();

    private StampCodeVerifier() {
        // Prevent instantiation.
    }

    /**
     * Normalizes a user-entered studio/maker code by removing whitespace and converting
     * characters to uppercase using {@link Locale#ROOT}.
     *
     * @param rawCode user-entered code string
     * @return normalized code, or an empty string if {@code rawCode} is {@code null}
     */
    public static String normalizeCode(String rawCode) {
        if (rawCode == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder(rawCode.length());
        for (int i = 0; i < rawCode.length(); i++) {
            char c = rawCode.charAt(i);
            if (!Character.isWhitespace(c)) {
                builder.append(c);
            }
        }
        return builder.toString().toUpperCase(Locale.ROOT);
    }

    /**
     * Computes a lowercase hex-encoded SHA-256 hash of {@code salt + ":" + normalizedCode}.
     *
     * @param rawCode studio/maker code (will be normalized before hashing)
     * @param salt    non-null salt string (may be empty if caller supplies none)
     * @return 64-character lowercase hexadecimal SHA-256 digest
     */
    public static String hashCode(String rawCode, String salt) {
        String normalized = normalizeCode(rawCode);
        String safeSalt = salt != null ? salt : "";
        byte[] digest = digestBytes(safeSalt + ":" + normalized);
        return toHex(digest);
    }

    /**
     * Verifies a user-entered code against the stored salted SHA-256 hex hash using
     * constant-time byte comparison.
     *
     * @param enteredCode  code entered by the visitor
     * @param expectedHash stored hex SHA-256 hash (must be 64 valid hex characters)
     * @param salt         salt associated with {@code expectedHash}
     * @return {@code true} only if the entered code is non-empty and matches {@code expectedHash}
     */
    public static boolean verify(String enteredCode, String expectedHash, String salt) {
        String normalized = normalizeCode(enteredCode);
        if (normalized.isEmpty() || expectedHash == null) {
            return false;
        }
        byte[] expectedBytes = fromHex(expectedHash.trim());
        if (expectedBytes == null || expectedBytes.length != 32) {
            return false;
        }
        String safeSalt = salt != null ? salt : "";
        byte[] actualBytes = digestBytes(safeSalt + ":" + normalized);
        return MessageDigest.isEqual(actualBytes, expectedBytes);
    }

    private static byte[] digestBytes(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance(HASH_ALGORITHM);
            return md.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable on this runtime", e);
        }
    }

    private static String toHex(byte[] bytes) {
        char[] hex = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int value = bytes[i] & 0xFF;
            hex[i * 2] = HEX_DIGITS[value >>> 4];
            hex[i * 2 + 1] = HEX_DIGITS[value & 0x0F];
        }
        return new String(hex);
    }

    private static byte[] fromHex(String hex) {
        int len = hex.length();
        if (len == 0 || (len % 2) != 0) {
            return null;
        }
        byte[] out = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            int high = Character.digit(hex.charAt(i), 16);
            int low = Character.digit(hex.charAt(i + 1), 16);
            if (high == -1 || low == -1) {
                return null;
            }
            out[i / 2] = (byte) ((high << 4) | low);
        }
        return out;
    }
}

