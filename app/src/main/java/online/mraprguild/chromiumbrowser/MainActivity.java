package online.mraprguild.chromiumbrowser;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.GeolocationPermissions;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import java.net.URLEncoder;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String DEFAULT_HOME = "https://www.google.com";
    private static final String PREFS = "browser_settings";
    private static final String BOOKMARKS = "bookmarks";
    private static final int FILE_CHOOSER_REQUEST = 4102;
    private static final int REQUEST_SITE_MEDIA = 4103;
    private static final int REQUEST_SITE_LOCATION = 4104;
    private static final int REQUEST_DOWNLOAD_STORAGE = 4105;
    private static final int REQUEST_NOTIFICATIONS = 4106;
    private static final String[] ENGINE_NAMES = {"Google", "DuckDuckGo", "Bing", "Brave Search"};
    private static final String DOWNLOAD_CHANNEL = "browser_downloads";
    private static final String[] AD_HOSTS = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "googletagservices.com", "googletagmanager.com", "adnxs.com", "adform.net", "advertising.com",
        "adsrvr.org", "adroll.com", "criteo.com", "taboola.com", "outbrain.com", "scorecardresearch.com",
        "ads-twitter.com", "analytics.twitter.com", "pixel.facebook.com",
        "hotjar.com", "segment.io", "mixpanel.com", "branch.io"
    };

    private WebView webView;
    private EditText addressBar;
    private ProgressBar progress;
    private android.webkit.ValueCallback<Uri[]> fileCallback;
    private SharedPreferences prefs;
    private boolean desktopMode;
    private boolean privateMode;
    private PermissionRequest pendingMediaRequest;
    private String[] pendingMediaAndroidPermissions;
    private android.webkit.GeolocationPermissions.Callback pendingLocationCallback;
    private String pendingLocationOrigin;
    private PendingDownload pendingDownload;

    private static final class PendingDownload {
        final String url, userAgent, contentDisposition, mimeType;
        PendingDownload(String u, String a, String c, String m) {
            url = u; userAgent = a; contentDisposition = c; mimeType = m;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(17, 19, 24));
        getWindow().setNavigationBarColor(Color.rgb(17, 19, 24));
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        desktopMode = prefs.getBoolean("desktop_mode", false);
        privateMode = prefs.getBoolean("private_mode", false);
        buildInterface();
        configureWebView();
        applyWebPreferences();
        if (state != null && !privateMode) webView.restoreState(state);
        else webView.loadUrl(homePage());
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
        addressBar.setHint(privateMode ? "Private search or website" : "Search or enter website");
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
        menu.setOnClickListener(v -> showMenu());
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
        nav.addView(buttonAction("⌂", v -> webView.loadUrl(homePage())), weight());
        nav.addView(buttonAction("↻", v -> webView.reload()), weight());
        nav.addView(buttonAction("＋", v -> {
            addressBar.setText(""); addressBar.requestFocus();
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(addressBar, InputMethodManager.SHOW_IMPLICIT);
        }), weight());
        root.addView(nav, new LinearLayout.LayoutParams(-1, dp(54)));
        setContentView(root);
    }

    private void configureWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setLoadsImagesAutomatically(true);
        s.setSupportMultipleWindows(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) s.setSafeBrowsingEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        webView.setBackgroundColor(Color.WHITE);
        webView.setWebViewClient(new WebViewClient() {
            @Override public android.webkit.WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                String host = request.getUrl().getHost();
                if (prefs.getBoolean("adblock", true) && isAdHost(host)) {
                    return new android.webkit.WebResourceResponse("text/plain", "UTF-8", 204, "No Content",
                        java.util.Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(view, request);
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
                if (scheme.equals("http") || scheme.equals("https")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
                catch (Exception ignored) { Toast.makeText(MainActivity.this, "No app can open this link", Toast.LENGTH_SHORT).show(); }
                return true;
            }
            @Override public void onPageStarted(WebView view, String url, android.graphics.Bitmap icon) { addressBar.setText(url); }
            @Override public void onPageFinished(WebView view, String url) { addressBar.setText(url); }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view, int value) {
                progress.setProgress(value); progress.setVisibility(value >= 100 ? View.GONE : View.VISIBLE);
            }
            @Override public void onReceivedTitle(WebView view, String title) {
                if (title != null && !title.isEmpty()) setTitle(title + " · MRAPRGUILD Browser");
            }
            @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                requestSiteLocation(origin, callback);
            }
            @Override public void onGeolocationPermissionsHidePrompt() {
                if (pendingLocationCallback != null) {
                    pendingLocationCallback.invoke(pendingLocationOrigin, false, false);
                    pendingLocationCallback = null; pendingLocationOrigin = null;
                }
            }
            @Override public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> requestSiteMedia(request));
            }
            @Override public void onPermissionRequestCanceled(PermissionRequest request) {
                if (pendingMediaRequest == request) clearPendingMediaRequest(false);
            }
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
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, length) ->
            startDownload(new PendingDownload(url, userAgent, contentDisposition, mimeType)));
    }

    private void applyWebPreferences() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(prefs.getBoolean("javascript", true));
        s.setDomStorageEnabled(!privateMode);
        s.setDatabaseEnabled(!privateMode);
        s.setCacheMode(privateMode ? WebSettings.LOAD_NO_CACHE : WebSettings.LOAD_DEFAULT);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(!privateMode);
        cm.setAcceptThirdPartyCookies(webView, !privateMode && prefs.getBoolean("third_party_cookies", false));
        s.setUserAgentString(desktopMode ? desktopUserAgent() : WebSettings.getDefaultUserAgent(this));
        s.setUseWideViewPort(desktopMode);
        s.setLoadWithOverviewMode(desktopMode);
        if (privateMode) webView.clearCache(true);
    }

    private String desktopUserAgent() {
        String base = WebSettings.getDefaultUserAgent(this);
        return base.replaceAll("; wv\\).*", ")").replaceAll("\\bMobile\\b", "").replaceAll("\\bAndroid\\b", "");
    }

    private void navigate(String input) {
        String value = input == null ? "" : input.trim();
        if (value.isEmpty()) return;
        String target;
        if (value.matches("(?i)^[a-z][a-z0-9+.-]*://.*")) target = value;
        else if (value.matches("(?i)^[a-z0-9.-]+\\.[a-z]{2,}(:[0-9]+)?(/.*)?$")) target = "https://" + value;
        else {
            try { target = searchUrl() + URLEncoder.encode(value, StandardCharsets.UTF_8.name()); }
            catch (Exception e) { target = homePage(); }
        }
        webView.loadUrl(target);
    }

    private String searchUrl() {
        switch (prefs.getString("search_engine", "Google")) {
            case "DuckDuckGo": return "https://duckduckgo.com/?q=";
            case "Bing": return "https://www.bing.com/search?q=";
            case "Brave Search": return "https://search.brave.com/search?q=";
            default: return "https://www.google.com/search?q=";
        }
    }

    private String homePage() { return prefs.getString("home_page", DEFAULT_HOME); }

    private boolean isAdHost(String host) {
        if (host == null) return false;
        String value = host.toLowerCase();
        for (String blocked : AD_HOSTS) {
            if (value.equals(blocked) || value.endsWith("." + blocked)) return true;
        }
        return false;
    }

    private void showMenu() {
        String[] items = {
            "Settings", "Bookmarks", "Bookmark this page",
            desktopMode ? "Use mobile site" : "Request desktop site",
            privateMode ? "Turn private browsing off" : "Start private browsing",
            "Share page", "Clear browsing data", "VPN settings", "About"
        };
        new AlertDialog.Builder(this).setTitle(privateMode ? "Private browsing" : "Browser tools").setItems(items, (dialog, which) -> {
            switch (which) {
                case 0: showSettings(); break;
                case 1: showBookmarks(); break;
                case 2: saveBookmark(); break;
                case 3: toggleDesktop(); break;
                case 4: togglePrivateMode(); break;
                case 5: sharePage(); break;
                case 6: confirmClearData(); break;
                case 7: openVpnSettings(); break;
                case 8: showAbout(); break;
            }
        }).show();
    }

    private void showSettings() {
        boolean js = prefs.getBoolean("javascript", true);
        boolean thirdParty = prefs.getBoolean("third_party_cookies", false);
        boolean adblock = prefs.getBoolean("adblock", true);
        String[] items = {
            "Search engine: " + prefs.getString("search_engine", "Google"),
            "Home page: " + homePage(),
            "JavaScript: " + (js ? "On" : "Off"),
            "Third-party cookies: " + (thirdParty ? "Allowed" : "Blocked"),
            "Ad blocker: " + (adblock ? "On" : "Off"),
            "Site permission status", "App notifications", "VPN settings", "Clear browsing data"
        };
        new AlertDialog.Builder(this).setTitle("Settings").setItems(items, (d, which) -> {
            switch (which) {
                case 0: chooseSearchEngine(); break;
                case 1: editHomePage(); break;
                case 2: prefs.edit().putBoolean("javascript", !js).apply(); applyWebPreferences(); webView.reload(); break;
                case 3: prefs.edit().putBoolean("third_party_cookies", !thirdParty).apply(); applyWebPreferences(); break;
                case 4: prefs.edit().putBoolean("adblock", !adblock).apply(); webView.reload(); break;
                case 5: showPermissionStatus(); break;
                case 6: requestNotificationPermission(); break;
                case 7: openVpnSettings(); break;
                case 8: confirmClearData(); break;
            }
        }).show();
    }

    private void chooseSearchEngine() {
        String current = prefs.getString("search_engine", "Google");
        int checked = 0;
        for (int i = 0; i < ENGINE_NAMES.length; i++) if (ENGINE_NAMES[i].equals(current)) checked = i;
        new AlertDialog.Builder(this).setTitle("Search engine").setSingleChoiceItems(ENGINE_NAMES, checked, (d, which) -> {
            prefs.edit().putString("search_engine", ENGINE_NAMES[which]).apply(); d.dismiss(); showSettings();
        }).setNegativeButton("Cancel", null).show();
    }

    private void editHomePage() {
        EditText input = new EditText(this);
        input.setSingleLine(true); input.setText(homePage()); input.setHint("https://example.com");
        new AlertDialog.Builder(this).setTitle("Home page URL").setView(input)
            .setNegativeButton("Cancel", null).setPositiveButton("Save", (d, w) -> {
                String value = input.getText().toString().trim();
                Uri uri = Uri.parse(value);
                if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null) {
                    prefs.edit().putString("home_page", value).apply(); Toast.makeText(this, "Home page saved", Toast.LENGTH_SHORT).show();
                } else Toast.makeText(this, "Enter a valid HTTPS address", Toast.LENGTH_LONG).show();
            }).show();
    }

    private void toggleDesktop() {
        desktopMode = !desktopMode;
        prefs.edit().putBoolean("desktop_mode", desktopMode).apply();
        applyWebPreferences(); webView.reload();
    }

    private void togglePrivateMode() {
        privateMode = !privateMode;
        prefs.edit().putBoolean("private_mode", privateMode).apply();
        applyWebPreferences();
        webView.clearHistory();
        addressBar.setHint(privateMode ? "Private search or website" : "Search or enter website");
        Toast.makeText(this, privateMode ? "Private browsing on · sites can still see your network address" : "Private browsing off", Toast.LENGTH_LONG).show();
        if (!privateMode) webView.reload();
    }

    private void requestSiteMedia(PermissionRequest request) {
        if (request == null || !isSecureOrigin(request.getOrigin().toString())) { if (request != null) request.deny(); return; }
        List<String> resources = new ArrayList<>();
        List<String> androidPermissions = new ArrayList<>();
        for (String resource : request.getResources()) {
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
                resources.add(resource); androidPermissions.add(Manifest.permission.CAMERA);
            } else if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) {
                resources.add(resource); androidPermissions.add(Manifest.permission.RECORD_AUDIO);
            }
        }
        if (resources.isEmpty()) { request.deny(); return; }
        String host = Uri.parse(request.getOrigin().toString()).getHost();
        String description = resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE) && resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
            ? "camera and microphone" : resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE) ? "camera" : "microphone";
        new AlertDialog.Builder(this).setTitle("Site permission")
            .setMessage(host + " wants to use your " + description + ". Allow only if you trust this site.")
            .setNegativeButton("Deny", (d, w) -> request.deny())
            .setPositiveButton("Continue", (d, w) -> {
                String[] needed = uniquePermissions(androidPermissions);
                boolean missing = false;
                for (String p : needed) if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) missing = true;
                if (!missing) grantMediaResources(request, resources.toArray(new String[0]));
                else { pendingMediaRequest = request; pendingMediaAndroidPermissions = resources.toArray(new String[0]); requestPermissions(needed, REQUEST_SITE_MEDIA); }
            }).show();
    }

    private void grantMediaResources(PermissionRequest request, String[] resources) {
        List<String> allowed = new ArrayList<>();
        for (String resource : resources) {
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource) && checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) allowed.add(resource);
            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource) && checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) allowed.add(resource);
        }
        if (allowed.isEmpty()) request.deny(); else request.grant(allowed.toArray(new String[0]));
    }

    private void clearPendingMediaRequest(boolean grant) {
        if (pendingMediaRequest != null) {
            if (grant) grantMediaResources(pendingMediaRequest, pendingMediaAndroidPermissions);
            else pendingMediaRequest.deny();
        }
        pendingMediaRequest = null; pendingMediaAndroidPermissions = null;
    }

    private void requestSiteLocation(String origin, android.webkit.GeolocationPermissions.Callback callback) {
        if (!isSecureOrigin(origin)) { callback.invoke(origin, false, false); return; }
        String host = Uri.parse(origin).getHost();
        new AlertDialog.Builder(this).setTitle("Location permission")
            .setMessage(host + " wants your device location. Allow only if you trust this site.")
            .setNegativeButton("Deny", (d, w) -> callback.invoke(origin, false, false))
            .setPositiveButton("Continue", (d, w) -> {
                if (hasLocationPermission()) callback.invoke(origin, true, false);
                else {
                    pendingLocationCallback = callback; pendingLocationOrigin = origin;
                    requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_SITE_LOCATION);
                }
            }).show();
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQUEST_SITE_MEDIA) {
            boolean allGranted = results.length > 0;
            for (int result : results) if (result != PackageManager.PERMISSION_GRANTED) allGranted = false;
            clearPendingMediaRequest(allGranted);
        } else if (requestCode == REQUEST_SITE_LOCATION) {
            if (pendingLocationCallback != null) {
                boolean granted = hasLocationPermission();
                pendingLocationCallback.invoke(pendingLocationOrigin, granted, false);
                pendingLocationCallback = null; pendingLocationOrigin = null;
            }
        } else if (requestCode == REQUEST_DOWNLOAD_STORAGE) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) enqueueDownload();
            else { pendingDownload = null; Toast.makeText(this, "Storage permission denied; download cancelled", Toast.LENGTH_LONG).show(); }
        } else if (requestCode == REQUEST_NOTIFICATIONS) {
            Toast.makeText(this, results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED ? "Notifications enabled" : "Notifications not enabled", Toast.LENGTH_SHORT).show();
        }
    }

    private void startDownload(PendingDownload download) {
        pendingDownload = download;
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            new AlertDialog.Builder(this).setTitle("Download permission")
                .setMessage("Allow storage access so Android can save this file in the Downloads folder.")
                .setNegativeButton("Cancel", (d, w) -> pendingDownload = null)
                .setPositiveButton("Continue", (d, w) -> requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_DOWNLOAD_STORAGE)).show();
        } else enqueueDownload();
    }

    private void enqueueDownload() {
        PendingDownload download = pendingDownload;
        if (download == null) return;
        try {
            String filename = URLUtil.guessFileName(download.url, download.contentDisposition, download.mimeType);
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(download.url));
            request.setTitle(filename); request.setDescription("Downloading with MRAPRGUILD Browser");
            request.setMimeType(download.mimeType);
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS, filename);
            if (download.userAgent != null) request.addRequestHeader("User-Agent", download.userAgent);
            request.setAllowedOverMetered(true); request.setAllowedOverRoaming(false);
            ((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(request);
            postDownloadNotification(filename);
            Toast.makeText(this, "Download started · check Downloads", Toast.LENGTH_SHORT).show();
        } catch (Exception e) { Toast.makeText(this, "Could not start download", Toast.LENGTH_SHORT).show(); }
        finally { pendingDownload = null; }
    }

    private void postDownloadNotification(String filename) {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager manager = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if (manager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(new NotificationChannel(DOWNLOAD_CHANNEL, "Browser downloads", NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent downloads = new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, downloads, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(this, DOWNLOAD_CHANNEL) : new Notification.Builder(this);
        builder.setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Download started")
            .setContentText(filename)
            .setContentIntent(contentIntent)
            .setAutoCancel(true);
        manager.notify(1, builder.build());
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) { Toast.makeText(this, "Android notifications are available", Toast.LENGTH_SHORT).show(); return; }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Notifications are already enabled", Toast.LENGTH_SHORT).show(); return;
        }
        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
    }

    private void showPermissionStatus() {
        String status = "Location: " + (hasLocationPermission() ? "allowed at Android level" : "not granted")
            + "\\nCamera: " + granted(Manifest.permission.CAMERA)
            + "\\nMicrophone: " + granted(Manifest.permission.RECORD_AUDIO)
            + "\\nNotifications: " + (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ? "allowed" : "not granted")
            + "\\nDownloads: " + (Build.VERSION.SDK_INT > 28 || checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED ? "ready" : "permission requested when needed");
        new AlertDialog.Builder(this).setTitle("Permission status").setMessage(status).setPositiveButton("OK", null).show();
    }

    private String granted(String permission) { return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED ? "allowed at Android level" : "not granted"; }

    private void openVpnSettings() {
        try { startActivity(new Intent(Settings.ACTION_VPN_SETTINGS)); }
        catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
    }

    private boolean isSecureOrigin(String origin) {
        Uri uri = Uri.parse(origin);
        return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null;
    }

    private String[] uniquePermissions(List<String> list) {
        Set<String> set = new LinkedHashSet<>(list);
        return set.toArray(new String[0]);
    }

    private void saveBookmark() {
        String url = webView.getUrl();
        if (url == null || url.isEmpty()) return;
        Set<String> set = new LinkedHashSet<>(prefs.getStringSet(BOOKMARKS, new LinkedHashSet<>()));
        set.add(url); prefs.edit().putStringSet(BOOKMARKS, set).apply();
        Toast.makeText(this, "Bookmark saved", Toast.LENGTH_SHORT).show();
    }

    private void showBookmarks() {
        List<String> list = new ArrayList<>(prefs.getStringSet(BOOKMARKS, new LinkedHashSet<>()));
        if (list.isEmpty()) { Toast.makeText(this, "No bookmarks yet", Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle("Bookmarks").setItems(list.toArray(new String[0]), (d, i) -> webView.loadUrl(list.get(i)))
            .setNegativeButton("Close", null).setNeutralButton("Remove all", (d, i) -> {
                prefs.edit().remove(BOOKMARKS).apply(); Toast.makeText(this, "Bookmarks removed", Toast.LENGTH_SHORT).show();
            }).show();
    }

    private void sharePage() {
        String url = webView.getUrl(); if (url == null) return;
        Intent send = new Intent(Intent.ACTION_SEND); send.setType("text/plain"); send.putExtra(Intent.EXTRA_TEXT, url);
        startActivity(Intent.createChooser(send, "Share page"));
    }

    private void confirmClearData() {
        new AlertDialog.Builder(this).setTitle("Clear browsing data?")
            .setMessage("This removes WebView cookies, cached pages, website storage and current history.")
            .setNegativeButton("Cancel", null).setPositiveButton("Clear", (d, i) -> {
                CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush();
                WebStorage.getInstance().deleteAllData(); webView.clearCache(true); webView.clearHistory();
                Toast.makeText(this, "Browsing data cleared", Toast.LENGTH_SHORT).show();
            }).show();
    }

    private void showAbout() {
        new AlertDialog.Builder(this).setTitle("MRAPRGUILD Browser")
            .setMessage("Version 1.1.0\nUses Android System WebView, based on Chromium. This independent project is not affiliated with Google or Chromium. VPN settings open Android system settings; this app does not provide a VPN tunnel. Private browsing reduces local WebView storage but does not hide your network address from websites or network providers.")
            .setPositiveButton("OK", null).show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST && fileCallback != null) {
            Uri[] results = resultCode == RESULT_OK && data != null && data.getData() != null ? new Uri[]{data.getData()} : null;
            fileCallback.onReceiveValue(results); fileCallback = null;
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out); if (webView != null && !privateMode) webView.saveState(out);
    }
    @Override protected void onDestroy() {
        if (pendingMediaRequest != null) clearPendingMediaRequest(false);
        if (pendingLocationCallback != null) { pendingLocationCallback.invoke(pendingLocationOrigin, false, false); pendingLocationCallback = null; }
        if (fileCallback != null) { fileCallback.onReceiveValue(null); fileCallback = null; }
        if (webView != null) webView.destroy();
        super.onDestroy();
    }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, dp(54), 1); }
    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE); b.setTextSize(21);
        b.setPadding(0, 0, 0, 0); b.setMinWidth(0); b.setMinimumWidth(0);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)); return b;
    }
    private Button buttonAction(String label, View.OnClickListener click) { Button b = button(label); b.setOnClickListener(click); return b; }
}
