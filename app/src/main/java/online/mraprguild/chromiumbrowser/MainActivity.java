package online.mraprguild.chromiumbrowser;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.URLUtil;
import android.os.Build;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String HOME = "https://www.google.com";
    private static final String PREFS = "browser_settings";
    private static final String BOOKMARKS = "bookmarks";
    private static final int FILE_CHOOSER_REQUEST = 4102;

    private WebView webView;
    private EditText addressBar;
    private ProgressBar progress;
    private boolean desktopMode = false;
    private android.webkit.ValueCallback<Uri[]> fileCallback;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(17, 19, 24));
        getWindow().setNavigationBarColor(Color.rgb(17, 19, 24));
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        buildInterface();
        configureWebView();
        if (state != null) webView.restoreState(state);
        else webView.loadUrl(HOME);
    }

    private void buildInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(17, 19, 24));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(10), dp(8), dp(8), dp(7));
        top.setBackgroundColor(Color.rgb(24, 27, 34));
        addressBar = new EditText(this);
        addressBar.setSingleLine(true);
        addressBar.setTextColor(Color.WHITE);
        addressBar.setHintTextColor(Color.LTGRAY);
        addressBar.setHint("Search or enter website");
        addressBar.setTextSize(15);
        addressBar.setPadding(dp(14), 0, dp(12), 0);
        addressBar.setBackgroundColor(Color.rgb(42, 46, 55));
        addressBar.setSelectAllOnFocus(true);
        addressBar.setImeOptions(EditorInfo.IME_ACTION_GO);
        addressBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                navigate(addressBar.getText().toString());
                ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(addressBar.getWindowToken(), 0);
                addressBar.clearFocus();
                return true;
            }
            return false;
        });
        top.addView(addressBar, new LinearLayout.LayoutParams(0, dp(46), 1));
        Button menu = button("⋮");
        menu.setOnClickListener(v -> showMenu(v));
        top.addView(menu, new LinearLayout.LayoutParams(dp(44), dp(46)));
        root.addView(top);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Color.rgb(229, 57, 53)));
        progress.setBackgroundColor(Color.rgb(24, 27, 34));
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

        FrameLayout page = new FrameLayout(this);
        webView = new WebView(this);
        page.addView(webView, new FrameLayout.LayoutParams(-1, -1));
        root.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(Color.rgb(24, 27, 34));
        nav.addView(buttonAction("‹", v -> { if (webView.canGoBack()) webView.goBack(); }), weight());
        nav.addView(buttonAction("›", v -> { if (webView.canGoForward()) webView.goForward(); }), weight());
        nav.addView(buttonAction("⌂", v -> webView.loadUrl(HOME)), weight());
        nav.addView(buttonAction("↻", v -> webView.reload()), weight());
        nav.addView(buttonAction("＋", v -> { addressBar.setText(""); addressBar.requestFocus(); ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(addressBar, InputMethodManager.SHOW_IMPLICIT); }), weight());
        root.addView(nav, new LinearLayout.LayoutParams(-1, dp(54)));
        setContentView(root);
    }

    private void configureWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadsImagesAutomatically(true);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) s.setSafeBrowsingEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        webView.setBackgroundColor(Color.WHITE);
        webView.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
                if (scheme.equals("http") || scheme.equals("https")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
                catch (Exception ignored) { Toast.makeText(MainActivity.this, "No app can open this link", Toast.LENGTH_SHORT).show(); }
                return true;
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) {
                addressBar.setText(url);
            }
            @Override public void onPageFinished(WebView view, String url) {
                addressBar.setText(url);
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int value) { progress.setProgress(value); progress.setVisibility(value >= 100 ? View.GONE : View.VISIBLE); }
            @Override public void onReceivedTitle(WebView view, String title) { if (title != null && !title.isEmpty()) setTitle(title + " · MRAPRGUILD Browser"); }
            @Override public boolean onShowFileChooser(WebView view, android.webkit.ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                try { startActivityForResult(Intent.createChooser(intent, "Choose a file"), FILE_CHOOSER_REQUEST); return true; }
                catch (Exception e) { fileCallback = null; return false; }
            }
        });
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, length) -> {
            try {
                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                request.setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType));
                request.setDescription("Downloading with MRAPRGUILD Browser");
                request.setMimeType(mimeType);
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(url, contentDisposition, mimeType));
                request.addRequestHeader("User-Agent", userAgent);
                request.setAllowedOverMetered(true);
                request.setAllowedOverRoaming(false);
                ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(request);
                Toast.makeText(this, "Download started", Toast.LENGTH_SHORT).show();
            } catch (Exception e) { Toast.makeText(this, "Could not start download", Toast.LENGTH_SHORT).show(); }
        });
    }

    private void navigate(String input) {
        String value = input == null ? "" : input.trim();
        if (value.isEmpty()) return;
        String target;
        if (value.matches("(?i)^[a-z][a-z0-9+.-]*://.*")) target = value;
        else if (value.matches("(?i)^[a-z0-9.-]+\\.[a-z]{2,}(:[0-9]+)?(/.*)?$")) target = "https://" + value;
        else {
            try { target = "https://www.google.com/search?q=" + URLEncoder.encode(value, StandardCharsets.UTF_8.name()); }
            catch (Exception e) { target = HOME; }
        }
        webView.loadUrl(target);
    }

    private void showMenu(View anchor) {
        String[] items = {"Bookmarks", "Bookmark this page", desktopMode ? "Use mobile site" : "Request desktop site", "Share page", "Clear browsing data", "About"};
        new AlertDialog.Builder(this).setTitle("Browser tools").setItems(items, (dialog, which) -> {
            switch (which) {
                case 0: showBookmarks(); break;
                case 1: saveBookmark(); break;
                case 2: toggleDesktop(); break;
                case 3: sharePage(); break;
                case 4: confirmClearData(); break;
                case 5: new AlertDialog.Builder(this).setTitle("MRAPRGUILD Browser").setMessage("Version 1.0.0\nUses the Android System WebView, which is based on Chromium. This is an independent project and is not affiliated with Google or the Chromium project.").setPositiveButton("OK", null).show(); break;
            }
        }).show();
    }

    private void toggleDesktop() {
        desktopMode = !desktopMode;
        WebSettings s = webView.getSettings();
        String base = WebSettings.getDefaultUserAgent(this);
        if (desktopMode) {
            String desktop = base.replaceAll("; wv\\).*", ")").replaceAll("\\bMobile\\b", "").replaceAll("\\bAndroid\\b", "");
            s.setUserAgentString(desktop);
        } else s.setUserAgentString(base);
        s.setUseWideViewPort(desktopMode);
        s.setLoadWithOverviewMode(desktopMode);
        webView.reload();
    }

    private void saveBookmark() {
        String url = webView.getUrl();
        if (url == null || url.isEmpty()) return;
        Set<String> set = new LinkedHashSet<>(prefs.getStringSet(BOOKMARKS, new LinkedHashSet<>()));
        set.add(url);
        prefs.edit().putStringSet(BOOKMARKS, set).apply();
        Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show();
    }

    private void showBookmarks() {
        List<String> list = new ArrayList<>(prefs.getStringSet(BOOKMARKS, new LinkedHashSet<>()));
        if (list.isEmpty()) { Toast.makeText(this, "No bookmarks yet", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("Bookmarks").setItems(list.toArray(new String[0]), (d, i) -> webView.loadUrl(list.get(i)))
            .setNegativeButton("Close", null).setNeutralButton("Remove all", (d, i) -> { prefs.edit().remove(BOOKMARKS).apply(); Toast.makeText(this, "Bookmarks removed", Toast.LENGTH_SHORT).show(); }).show();
    }

    private void sharePage() {
        String url = webView.getUrl();
        if (url == null) return;
        Intent send = new Intent(Intent.ACTION_SEND); send.setType("text/plain"); send.putExtra(Intent.EXTRA_TEXT, url);
        startActivity(Intent.createChooser(send, "Share page"));
    }

    private void confirmClearData() {
        new AlertDialog.Builder(this).setTitle("Clear browsing data?").setMessage("This removes WebView cookies, cached pages, local website storage and current history.")
            .setNegativeButton("Cancel", null).setPositiveButton("Clear", (d, i) -> {
                CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush();
                WebStorage.getInstance().deleteAllData(); webView.clearCache(true); webView.clearHistory();
                Toast.makeText(this, "Browsing data cleared", Toast.LENGTH_SHORT).show();
            }).show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST && fileCallback != null) {
            Uri[] results = (resultCode == RESULT_OK && data != null && data.getData() != null) ? new Uri[]{data.getData()} : null;
            fileCallback.onReceiveValue(results); fileCallback = null;
        }
    }

    @Override public void onBackPressed() { if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed(); }
    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); if (webView != null) webView.saveState(out); }
    @Override protected void onDestroy() { if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; } if (webView != null) webView.destroy(); super.onDestroy(); }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, dp(54), 1); }
    private Button button(String label) { Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE); b.setTextSize(21); b.setPadding(0, 0, 0, 0); b.setMinWidth(0); b.setMinimumWidth(0); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)); return b; }
    private Button buttonAction(String label, View.OnClickListener click) { Button b = button(label); b.setOnClickListener(click); return b; }
}
