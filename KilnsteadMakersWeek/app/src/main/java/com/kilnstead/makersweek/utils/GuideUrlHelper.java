package com.kilnstead.makersweek.utils;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Validates local HTML guide paths and enforces the {@code WebViewAssetLoader} virtual HTTPS
 * origin so Intent extras or links cannot trigger path traversal or arbitrary URL loading.
 *
 * <p>Contains no Android framework dependencies so it can be unit-tested on the JVM.</p>
 */
public final class GuideUrlHelper {

    private GuideUrlHelper() {
        // Prevent instantiation.
    }

    /**
     * Validates a relative asset path under {@code guides/} (optionally including a {@code #anchor})
     * and converts it to the {@code WebViewAssetLoader} URL.
     *
     * @param assetPath relative path such as {@code guides/venue_guide.html#sample_kiln_barn}
     * @param anchor    optional fragment identifier (overrides any fragment absent from {@code assetPath})
     * @return safe {@code https://appassets.androidplatform.net/assets/guides/...} URL, or {@code null} if invalid
     */
    public static String buildSafeGuideUrl(String assetPath, String anchor) {
        if (assetPath == null) {
            return null;
        }
        String trimmed = assetPath.trim();
        if (!isSafeGuideAssetPath(trimmed)) {
            return null;
        }

        String result = Constants.APP_ASSETS_BASE_URL + trimmed;
        if (!trimmed.contains("#") && anchor != null && !anchor.trim().isEmpty()) {
            String cleanAnchor = anchor.trim();
            if (!isSafeAnchor(cleanAnchor)) {
                return null;
            }
            result = result + "#" + cleanAnchor;
        }
        return result;
    }

    /**
     * Checks whether a relative asset path safely points to an HTML file under {@code guides/}.
     */
    public static boolean isSafeGuideAssetPath(String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        if (!path.startsWith("guides/") || path.contains("..") || path.contains("\\")) {
            return false;
        }
        int hashIndex = path.indexOf('#');
        String filePart = hashIndex >= 0 ? path.substring(0, hashIndex) : path;
        if (hashIndex >= 0 && path.indexOf('#', hashIndex + 1) >= 0) {
            return false;
        }
        if (!filePart.endsWith(".html") && !filePart.endsWith(".htm")) {
            return false;
        }
        for (int i = 0; i < filePart.length(); i++) {
            char c = filePart.charAt(i);
            if (!isSafePathChar(c)) {
                return false;
            }
        }
        if (hashIndex >= 0) {
            String fragment = path.substring(hashIndex + 1);
            if (fragment.isEmpty() || !isSafeAnchor(fragment)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns {@code true} only if {@code url} is served from the local
     * {@code https://appassets.androidplatform.net/assets/} virtual origin.
     */
    public static boolean isAppAssetsUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return false;
        }
        try {
            URI uri = new URI(url.trim());
            return "https".equalsIgnoreCase(uri.getScheme())
                    && Constants.APP_ASSETS_HOST.equalsIgnoreCase(uri.getHost())
                    && uri.getPath() != null
                    && uri.getPath().startsWith("/assets/");
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /**
     * Returns {@code true} if {@code url} is an external HTTPS link safe to hand off to a browser.
     */
    public static boolean isExternalHttpsUrl(String url) {
        if (url == null || url.trim().isEmpty() || isAppAssetsUrl(url)) {
            return false;
        }
        try {
            URI uri = new URI(url.trim());
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && !uri.getHost().trim().isEmpty();
        } catch (URISyntaxException e) {
            return false;
        }
    }

    private static boolean isSafePathChar(char c) {
        return (c >= 'a' && c <= 'z')
                || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9')
                || c == '.' || c == '_' || c == '/' || c == '-';
    }

    private static boolean isSafeAnchor(String anchor) {
        for (int i = 0; i < anchor.length(); i++) {
            char c = anchor.charAt(i);
            boolean safe = (c >= 'a' && c <= 'z')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9')
                    || c == '_' || c == '-';
            if (!safe) {
                return false;
            }
        }
        return true;
    }
}

