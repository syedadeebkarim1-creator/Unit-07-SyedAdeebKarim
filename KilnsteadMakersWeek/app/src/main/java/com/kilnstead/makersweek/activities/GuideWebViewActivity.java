package com.kilnstead.makersweek.activities;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewFeature;

import com.google.android.material.snackbar.Snackbar;
import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.GuideUrlHelper;

/**
 * Displays local HTML venue and accessibility guides served securely from app assets via
 * {@link WebViewAssetLoader} over {@code https://appassets.androidplatform.net/assets/}.
 *
 * <p>Hardened defaults: JavaScript, DOM storage, file access, content access, and mixed content
 * are all disabled. Only the local virtual asset origin may load inside the WebView.</p>
 */
public class GuideWebViewActivity extends BaseAppActivity {

    private static final String STATE_WEBVIEW = "state_guide_webview";

    private WebView webView;
    private ProgressBar progressBar;
    private View layoutError;
    private TextView tvError;
    private View btnRetry;

    private WebViewAssetLoader assetLoader;
    private String initialGuideUrl;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guide_webview);
        applyStandardWindowInsets();

        String customTitle = getIntent().getStringExtra(Constants.EXTRA_GUIDE_TITLE);
        String assetPath = getIntent().getStringExtra(Constants.EXTRA_GUIDE_ASSET);
        String anchor = getIntent().getStringExtra(Constants.EXTRA_GUIDE_ANCHOR);

        int defaultTitleRes = Constants.ASSET_GUIDE_ACCESSIBILITY.equals(assetPath)
                ? R.string.title_accessibility_guide
                : R.string.title_venue_guide;
        setupToolbar(R.id.toolbar, defaultTitleRes, true);
        if (customTitle != null && !customTitle.trim().isEmpty() && getSupportActionBar() != null) {
            getSupportActionBar().setTitle(customTitle.trim());
        }

        webView = findViewById(R.id.webViewGuide);
        progressBar = findViewById(R.id.progressGuide);
        layoutError = findViewById(R.id.layoutGuideError);
        tvError = findViewById(R.id.tvGuideError);
        btnRetry = findViewById(R.id.btnGuideRetry);

        initialGuideUrl = GuideUrlHelper.buildSafeGuideUrl(assetPath, anchor);

        assetLoader = new WebViewAssetLoader.Builder()
                .setDomain(Constants.APP_ASSETS_HOST)
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        configureHardenedWebView();
        configureBackNavigation();

        btnRetry.setOnClickListener(v -> {
            if (initialGuideUrl != null) {
                layoutError.setVisibility(View.GONE);
                webView.setVisibility(View.VISIBLE);
                webView.loadUrl(initialGuideUrl);
            }
        });

        if (initialGuideUrl == null) {
            showError(R.string.msg_guide_invalid, false);
            return;
        }

        Bundle webState = savedInstanceState != null ? savedInstanceState.getBundle(STATE_WEBVIEW) : null;
        if (webState != null) {
            webView.restoreState(webState);
        } else {
            webView.loadUrl(initialGuideUrl);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            Bundle webState = new Bundle();
            webView.saveState(webState);
            outState.putBundle(STATE_WEBVIEW, webState);
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            ViewGroup parent = (ViewGroup) webView.getParent();
            if (parent != null) {
                parent.removeView(webView);
            }
            webView.stopLoading();
            webView.setWebViewClient(new WebViewClient());
            webView.loadUrl("about:blank");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private void configureHardenedWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(false);
        settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);

        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, true);
        }

        webView.setWebViewClient(new WebViewClient() {
            @Nullable
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String url = uri != null ? uri.toString() : "";
                if (GuideUrlHelper.isAppAssetsUrl(url)) {
                    return false; // Allow local guide asset navigation inside WebView.
                }
                if (GuideUrlHelper.isExternalHttpsUrl(url)) {
                    openExternalHttpsLink(uri);
                }
                // Block all non-local non-HTTPS schemes (http, file, content, javascript, etc.).
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (isUiActive()) {
                    progressBar.setVisibility(View.VISIBLE);
                    layoutError.setVisibility(View.GONE);
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (isUiActive()) {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public void onReceivedError(
                    WebView view,
                    WebResourceRequest request,
                    WebResourceError error
            ) {
                if (isUiActive() && request.isForMainFrame()) {
                    showError(R.string.msg_guide_load_error, true);
                }
            }
        });
    }

    private void configureBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView != null && webView.canGoBack()) {
                    webView.goBack();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private void openExternalHttpsLink(Uri uri) {
        Intent browserIntent = new Intent(Intent.ACTION_VIEW, uri);
        try {
            startActivity(Intent.createChooser(browserIntent, getString(R.string.title_venue_guide)));
        } catch (ActivityNotFoundException e) {
            Snackbar.make(findViewById(R.id.main), R.string.msg_no_browser_app, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void showError(int messageResId, boolean allowRetry) {
        progressBar.setVisibility(View.GONE);
        webView.setVisibility(View.GONE);
        layoutError.setVisibility(View.VISIBLE);
        tvError.setText(messageResId);
        btnRetry.setVisibility(allowRetry ? View.VISIBLE : View.GONE);
    }
}

