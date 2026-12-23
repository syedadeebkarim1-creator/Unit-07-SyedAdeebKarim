package com.kilnstead.makersweek.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class GuideUrlHelperTest {

    @Test
    public void buildSafeGuideUrl_acceptsValidLocalGuidesAndAnchors() {
        assertEquals(
                "https://appassets.androidplatform.net/assets/guides/venue_guide.html",
                GuideUrlHelper.buildSafeGuideUrl("guides/venue_guide.html", null)
        );
        assertEquals(
                "https://appassets.androidplatform.net/assets/guides/venue_guide.html#sample_kiln_barn",
                GuideUrlHelper.buildSafeGuideUrl("guides/venue_guide.html#sample_kiln_barn", null)
        );
        assertEquals(
                "https://appassets.androidplatform.net/assets/guides/venue_guide.html#sample_wood_studio",
                GuideUrlHelper.buildSafeGuideUrl("guides/venue_guide.html", "sample_wood_studio")
        );
        assertEquals(
                "https://appassets.androidplatform.net/assets/guides/accessibility_guide.html",
                GuideUrlHelper.buildSafeGuideUrl("guides/accessibility_guide.html", null)
        );
    }

    @Test
    public void buildSafeGuideUrl_rejectsTraversalSchemesAndInvalidAnchors() {
        assertNull(GuideUrlHelper.buildSafeGuideUrl(null, null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("", null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("guides/../secret.html", null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("guides\\venue_guide.html", null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("file:///android_asset/guides/venue_guide.html", null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("http://example.com/guide.html", null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("https://evil.example/guide.html", null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("javascript:alert(1)", null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("guides/venue_guide.html#bad?query=1", null));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("guides/venue_guide.html", "bad/anchor"));
        assertNull(GuideUrlHelper.buildSafeGuideUrl("guides/guide_styles.css", null));
    }

    @Test
    public void originHelpers_classifyInternalExternalAndUnsafeUrls() {
        assertTrue(GuideUrlHelper.isAppAssetsUrl("https://appassets.androidplatform.net/assets/guides/venue_guide.html"));
        assertFalse(GuideUrlHelper.isAppAssetsUrl("http://appassets.androidplatform.net/assets/guides/venue_guide.html"));
        assertFalse(GuideUrlHelper.isAppAssetsUrl("https://evil.example/assets/guides/venue_guide.html"));

        assertTrue(GuideUrlHelper.isExternalHttpsUrl("https://example.org/info"));
        assertFalse(GuideUrlHelper.isExternalHttpsUrl("https://appassets.androidplatform.net/assets/guides/venue_guide.html"));
        assertFalse(GuideUrlHelper.isExternalHttpsUrl("http://example.org/info"));
        assertFalse(GuideUrlHelper.isExternalHttpsUrl("javascript:void(0)"));
    }
}

