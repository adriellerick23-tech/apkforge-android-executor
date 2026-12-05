package com.apkforge.runtime;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {
    private WebView webView;
    private TextView loadingView;
    private boolean showingFallback;

    private void showFallback(String title, String detail) {
        if (showingFallback) return;
        showingFallback = true;
        if (webView != null) webView.stopLoading();
        TextView message = new TextView(this);
        message.setTextColor(Color.rgb(230, 238, 245));
        message.setBackgroundColor(Color.rgb(5, 6, 8));
        message.setTextSize(16f);
        message.setGravity(Gravity.CENTER);
        message.setPadding(48, 48, 48, 48);
        message.setText(title + "\n\n" + detail);
        setContentView(message);
    }

    private TextView makeLoadingView() {
        TextView loading = new TextView(this);
        loading.setTextColor(Color.rgb(249, 241, 231));
        loading.setBackgroundColor(Color.rgb(8, 10, 12));
        loading.setTextSize(20f);
        loading.setGravity(Gravity.CENTER);
        loading.setPadding(48, 48, 48, 48);
        loading.setText("REDE MORTA\n\nCARREGANDO OPERAÇÃO…");
        return loading;
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            FrameLayout root = new FrameLayout(this);
            WebView view = new WebView(this);
            webView = view;
            loadingView = makeLoadingView();
            root.addView(view, new FrameLayout.LayoutParams(-1, -1));
            root.addView(loadingView, new FrameLayout.LayoutParams(-1, -1));
            setContentView(root);

            view.getSettings().setJavaScriptEnabled(true);
            view.getSettings().setDomStorageEnabled(true);
            view.getSettings().setDatabaseEnabled(true);
            view.getSettings().setAllowFileAccess(true);
            view.getSettings().setAllowContentAccess(true);
            view.getSettings().setAllowFileAccessFromFileURLs(true);
            view.getSettings().setAllowUniversalAccessFromFileURLs(true);
            view.getSettings().setJavaScriptCanOpenWindowsAutomatically(false);
            view.getSettings().setSupportMultipleWindows(false);
            view.getSettings().setMediaPlaybackRequiresUserGesture(false);
            view.getSettings().setSafeBrowsingEnabled(true);

            final WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                    .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                    .build();
            view.setWebViewClient(new WebViewClient() {
                @Override
                public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                    return assetLoader.shouldInterceptRequest(request.getUrl());
                }

                @Override
                public void onPageFinished(WebView view, String url) {
                    if (loadingView != null) loadingView.setVisibility(View.GONE);
                }

                @Override
                public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                    showFallback("Não foi possível abrir o app", "O jogo local encontrou um erro. Código: " + errorCode);
                }

                @Override
                public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                    if (request.isForMainFrame()) {
                        showFallback("Não foi possível abrir o app", "O jogo local encontrou um erro. Código: " + error.getErrorCode());
                    }
                }

                @Override
                public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse errorResponse) {
                    if (request.isForMainFrame() && errorResponse.getStatusCode() >= 400) {
                        showFallback("O site não respondeu", "HTTP " + errorResponse.getStatusCode());
                    }
                }

                @Override
                public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
                    showFallback("O motor do app foi reiniciado", "Feche e abra o APK novamente.");
                    return true;
                }
            });
            view.setWebChromeClient(new WebChromeClient());
            String mode = BuildConfig.APKFORGE_MODE;
            String target = BuildConfig.APKFORGE_URL;
            if ("local".equals(mode)) {
                view.loadUrl("https://appassets.androidplatform.net/assets/index.html");
            } else if (target != null && target.startsWith("https://")) {
                view.loadUrl(target);
            } else {
                showFallback("Configuração inválida", "Este APK não recebeu uma URL HTTPS válida.");
            }
        } catch (Throwable error) {
            showFallback("Falha ao iniciar o app", "Erro no runtime Android: " + error.getClass().getSimpleName());
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.clearHistory();
            webView.removeAllViews();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(new WebViewClient());
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
