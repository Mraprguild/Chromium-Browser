package online.mraprguild.chromiumbrowser;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.net.VpnService;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.mozilla.geckoview.AllowOrDeny;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;

import java.net.URLEncoder;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONObject;
import com.wireguard.android.backend.GoBackend;
import com.wireguard.android.backend.Tunnel;
import com.wireguard.config.Config;

public class MainActivity extends Activity {
    private static final String PREFS="browser_settings", BOOKMARKS="bookmarks";
    private static final String DEFAULT_HOME="https://www.google.com";
    private static final String LATEST_RELEASE_API="https://api.github.com/repos/Mraprguild/Chromium-Browser/releases/latest";
    private static final String APP_VERSION="1.3.7";
    private static final String PROTON_VPN_PACKAGE="ch.protonvpn.android";
    private static final int REQUEST_IMPORT_WG_CONFIG=4110, REQUEST_WG_PERMISSION=4111;
    private static final String WG_KEY_ALIAS="mraprguild_browser_wireguard_config";
    private static final String[] ENGINES={"Google","DuckDuckGo","Bing","Brave Search"};
    private static final String[] THEMES={"Crimson","Ruby","Rose","Coral","Amber","Sunset","Gold","Lime","Forest","Emerald","Mint","Teal","Ocean","Cyan","Sky","Azure","Indigo","Violet","Amethyst","Purple","Fuchsia","Magenta","Berry","Slate","Graphite","Silver","Chocolate","Copper","Arctic","Neon"};
    private static final int[] ACCENTS={0xffe53935,0xffd32f2f,0xffec407a,0xffff7043,0xffffa000,0xffff5722,0xffc0a000,0xff8bc34a,0xff2e7d32,0xff00897b,0xff26a69a,0xff009688,0xff1976d2,0xff00acc1,0xff29b6f6,0xff0288d1,0xff3949ab,0xff5e35b1,0xff7e57c2,0xff8e24aa,0xffd81b60,0xffab47bc,0xffad1457,0xff607d8b,0xff455a64,0xff90a4ae,0xff795548,0xffbf6b3b,0xff80cbc4,0xff00e5ff};

    private static GoBackend wireGuardBackend;
    private static Tunnel wireGuardTunnel;
    private static volatile Config wireGuardConfig;
    private static volatile boolean wireGuardConnected;

    private SharedPreferences prefs;
    private GeckoRuntime runtime;
    private GeckoSession session;
    private GeckoView geckoView;
    private EditText address;
    private ProgressBar progress;
    private LinearLayout root, top, bottom;
    private TextView privateBadge;
    private boolean privateMode, darkMode=true, canBack, canForward;
    private int themeIndex;
    private GeckoSession.PermissionDelegate.Callback pendingAndroidPermission;
    private String[] pendingPermissions;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences(PREFS,MODE_PRIVATE);
        privateMode=prefs.getBoolean("private_mode",false);
        darkMode=prefs.getBoolean("dark_mode",true);
        themeIndex=Math.max(0,Math.min(THEMES.length-1,prefs.getInt("theme_index",0)));
        runtime=GeckoRuntime.create(this,new GeckoRuntimeSettings.Builder().build());
        initializeWireGuard();
        buildInterface();
        openBrowserSession(null);
        new Handler(Looper.getMainLooper()).postDelayed(this::checkForUpdate,1800);
    }

    private void buildInterface() {
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        top=new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setPadding(dp(10),dp(7),dp(7),dp(7));
        TextView brand=new TextView(this); brand.setText("M"); brand.setTextSize(22); brand.setTypeface(null,1); brand.setGravity(Gravity.CENTER); brand.setTextColor(0xffe53935); brand.setContentDescription("Mraprguild Browser");
        top.addView(brand,new LinearLayout.LayoutParams(dp(34),dp(44)));
        address=new EditText(this); address.setSingleLine(true); address.setTextSize(15); address.setSelectAllOnFocus(true);
        address.setPadding(dp(13),0,dp(10),0); address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_GO || (event!=null && event.getKeyCode()==KeyEvent.KEYCODE_ENTER)) {
                navigate(address.getText().toString());
                ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);
                address.clearFocus(); return true;
            } return false;
        });
        top.addView(address,new LinearLayout.LayoutParams(0,dp(46),1));
        Button menu=smallButton("⋮"); menu.setContentDescription("Browser menu and settings"); menu.setOnClickListener(v->showMenu()); top.addView(menu,new LinearLayout.LayoutParams(dp(42),dp(46)));
        root.addView(top);
        privateBadge=new TextView(this); privateBadge.setText("  PRIVATE BROWSING  ·  session data is not saved  "); privateBadge.setTextSize(11); privateBadge.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(privateBadge,new LinearLayout.LayoutParams(-1,dp(26)));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); progress.setMax(100); root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        FrameLayout page=new FrameLayout(this); geckoView=new GeckoView(this); page.addView(geckoView,new FrameLayout.LayoutParams(-1,-1));
        root.addView(page,new LinearLayout.LayoutParams(-1,0,1));
        bottom=new LinearLayout(this); bottom.setGravity(Gravity.CENTER); 
        bottom.addView(actionButton("‹",()->{if(canBack)session.goBack();}),weight());
        bottom.addView(actionButton("›",()->{if(canForward)session.goForward();}),weight());
        bottom.addView(actionButton("⌂",()->session.loadUri(homePage())),weight());
        bottom.addView(actionButton("↻",()->session.reload()),weight());
        root.addView(bottom,new LinearLayout.LayoutParams(-1,dp(52)));
        setContentView(root); applyTheme();
    }

    private void openBrowserSession(String uri) {
        if(session!=null) { try {session.close();} catch(Exception ignored){} }
        GeckoSessionSettings settings=new GeckoSessionSettings.Builder()
            .usePrivateMode(privateMode)
            .useTrackingProtection(prefs.getBoolean("adblock",true))
            .userAgentMode(prefs.getBoolean("desktop_mode",false)?GeckoSessionSettings.USER_AGENT_MODE_DESKTOP:GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
            .viewportMode(prefs.getBoolean("desktop_mode",false)?GeckoSessionSettings.VIEWPORT_MODE_DESKTOP:GeckoSessionSettings.VIEWPORT_MODE_MOBILE)
            .allowJavascript(prefs.getBoolean("javascript",true)).build();
        session=new GeckoSession(settings);
        session.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override public void onLocationChange(GeckoSession s,String url,List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean gesture) {
                runOnUiThread(()->{ if(url!=null) address.setText(url); });
            }
            @Override public void onCanGoBack(GeckoSession s,boolean value){canBack=value;}
            @Override public void onCanGoForward(GeckoSession s,boolean value){canForward=value;}
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,GeckoSession.NavigationDelegate.LoadRequest request) {
                Uri link=Uri.parse(request.uri); String scheme=link.getScheme()==null?"":link.getScheme().toLowerCase();
                if(scheme.equals("http")||scheme.equals("https")) return GeckoResult.fromValue(AllowOrDeny.ALLOW);
                try {startActivity(new Intent(Intent.ACTION_VIEW,link));} catch(Exception ignored){}
                return GeckoResult.fromValue(AllowOrDeny.DENY);
            }
        });
        session.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override public void onProgressChange(GeckoSession s,int value){runOnUiThread(()->{progress.setProgress(value);progress.setVisibility(value>=100?View.GONE:View.VISIBLE);});}
            @Override public void onPageStart(GeckoSession s,String url){runOnUiThread(()->progress.setVisibility(View.VISIBLE));}
            @Override public void onPageStop(GeckoSession s,boolean success){runOnUiThread(()->progress.setVisibility(View.GONE));}
        });
        session.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onTitleChange(GeckoSession s,String title){if(title!=null&&!title.isEmpty())runOnUiThread(()->setTitle(title+" · Mraprguild Browser"));}
            @Override public void onExternalResponse(GeckoSession s,org.mozilla.geckoview.WebResponse response) {
                String mime=response.headers==null?null:response.headers.get("content-type");
                runOnUiThread(()->download(response.uri,mime));
            }
        });
        session.setPermissionDelegate(permissionDelegate());
        session.open(runtime); geckoView.setSession(session);
        String target=uri;
        if(target==null && !privateMode && getLastNonConfigurationInstance() instanceof String) target=(String)getLastNonConfigurationInstance();
        if(target==null) target=homePage();
        session.loadUri(target);
    }

    private GeckoSession.PermissionDelegate permissionDelegate() {
        return new GeckoSession.PermissionDelegate() {
            @Override public void onAndroidPermissionsRequest(GeckoSession s,String[] permissions,GeckoSession.PermissionDelegate.Callback callback) {
                List<String> missing=new ArrayList<>();
                if(permissions!=null) for(String permission:permissions) if(checkSelfPermission(permission)!=PackageManager.PERMISSION_GRANTED) missing.add(permission);
                if(missing.isEmpty()) callback.grant();
                else { pendingAndroidPermission=callback; pendingPermissions=missing.toArray(new String[0]); requestPermissions(pendingPermissions,4103); }
            }
            @Override public void onMediaPermissionRequest(GeckoSession s,String uri,GeckoSession.PermissionDelegate.MediaSource[] video,GeckoSession.PermissionDelegate.MediaSource[] audio,GeckoSession.PermissionDelegate.MediaCallback callback) {
                if(!isHttps(uri) || (video==null && audio==null)){callback.reject();return;}
                String host=Uri.parse(uri).getHost();
                new AlertDialog.Builder(MainActivity.this).setTitle("Site permission")
                    .setMessage(host+" requests camera or microphone access. Allow only if you trust this site.")
                    .setNegativeButton("Deny",(d,w)->callback.reject())
                    .setPositiveButton("Allow",(d,w)->callback.grant(video==null||video.length==0?null:video[0],audio==null||audio.length==0?null:audio[0])).show();
            }
            @Override public GeckoResult<Integer> onContentPermissionRequest(GeckoSession s,GeckoSession.PermissionDelegate.ContentPermission permission) {
                if(permission.permission==GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION) {
                    GeckoResult<Integer> result=new GeckoResult<>(); String uri=permission.uri;
                    if(!isHttps(uri)) return GeckoResult.fromValue(permission.VALUE_DENY);
                    new AlertDialog.Builder(MainActivity.this).setTitle("Location permission").setMessage(Uri.parse(uri).getHost()+" wants your location.")
                        .setNegativeButton("Deny",(d,w)->result.complete(permission.VALUE_DENY))
                        .setPositiveButton("Allow",(d,w)->result.complete(permission.VALUE_ALLOW)).show(); return result;
                }
                return GeckoResult.fromValue(permission.VALUE_DENY);
            }
        };
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==4103 && pendingAndroidPermission!=null) {
            boolean ok=results.length>0; for(int result:results) if(result!=PackageManager.PERMISSION_GRANTED) ok=false;
            if(ok) pendingAndroidPermission.grant(); else pendingAndroidPermission.reject();
            pendingAndroidPermission=null;pendingPermissions=null;
        }
    }

    private void navigate(String input) {
        String value=input==null?"":input.trim(); if(value.isEmpty())return; String target;
        if(value.matches("(?i)^[a-z][a-z0-9+.-]*://.*"))target=value;
        else if(value.matches("(?i)^[a-z0-9.-]+\\.[a-z]{2,}(:[0-9]+)?(/.*)?$"))target="https://"+value;
        else try {target=searchUrl()+URLEncoder.encode(value,StandardCharsets.UTF_8.name());} catch(Exception e){target=homePage();}
        session.loadUri(target);
    }
    private String searchUrl(){switch(prefs.getString("search_engine","Google")){case "DuckDuckGo":return "https://duckduckgo.com/?q=";case "Bing":return "https://www.bing.com/search?q=";case "Brave Search":return "https://search.brave.com/search?q=";default:return "https://www.google.com/search?q=";}}
    private String homePage(){return prefs.getString("home_page",DEFAULT_HOME);}
    private boolean isHttps(String value){Uri u=Uri.parse(value);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null;}

    private void showMenu() {
        ScrollView scroll=new ScrollView(this); LinearLayout panel=new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL); panel.setPadding(dp(14),dp(4),dp(14),dp(10)); scroll.addView(panel);
        TextView intro=new TextView(this); intro.setText("Mraprguild Browser  ·  Browser tools"); intro.setTextSize(14); intro.setTextColor(ACCENTS[themeIndex]); intro.setPadding(dp(4),dp(8),dp(4),dp(12)); panel.addView(intro);
        Runnable[] actions={this::showSettings,this::showBookmarks,this::saveBookmark,this::togglePrivateMode,this::sharePage,()->session.reload(),this::chooseTheme,this::permissionStatus,this::confirmClearData,this::showVpnManager,this::openProtonVpn,this::showAbout};
        String[] icons={"⚙","☆","＋","◉","↗","↻","◐","●","⌫","◈","⇄","ⓘ"};
        String[] labels={"Settings","Bookmarks","Add bookmark",privateMode?"Private: On":"Private browsing","Share page","Reload page","Themes","Site permissions","Clear browsing data","VPN config","Proton VPN","About browser"};
        for(int i=0;i<labels.length;i+=2){LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);panel.addView(row,new LinearLayout.LayoutParams(-1,-2));addMenuTile(row,icons[i],labels[i],actions[i]);if(i+1<labels.length)addMenuTile(row,icons[i+1],labels[i+1],actions[i+1]);}
        new AlertDialog.Builder(this).setTitle("More options").setView(scroll).setNegativeButton("Close",null).show();
    }
    private void checkForUpdate(){
        new Thread(()->{
            HttpURLConnection connection=null;
            try{
                connection=(HttpURLConnection)new URL(LATEST_RELEASE_API).openConnection();
                connection.setRequestMethod("GET");connection.setConnectTimeout(7000);connection.setReadTimeout(7000);
                connection.setRequestProperty("Accept","application/vnd.github+json");connection.setRequestProperty("User-Agent","Mraprguild-Browser-Android");
                if(connection.getResponseCode()!=200)return;
                StringBuilder json=new StringBuilder();try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream(),StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)json.append(line);}
                JSONObject release=new JSONObject(json.toString());String tag=release.optString("tag_name","").trim();
                if(tag.startsWith("v")||tag.startsWith("V"))tag=tag.substring(1);
                if(tag.isEmpty()||!isNewerVersion(tag,APP_VERSION))return;
                String version=tag;String notes=release.optString("body","").trim();
                runOnUiThread(()->{if(!isFinishing()&&!prefs.getBoolean("update_prompted_"+version,false)){prefs.edit().putBoolean("update_prompted_"+version,true).apply();showUpdateDialog(version,notes);}});
            }catch(Exception ignored){}finally{if(connection!=null)connection.disconnect();}
        },"browser-update-check").start();
    }
    private boolean isNewerVersion(String candidate,String installed){
        try{String[] a=candidate.split("\\."),b=installed.split("\\.");int n=Math.max(a.length,b.length);for(int i=0;i<n;i++){int av=i<a.length?Integer.parseInt(a[i].replaceAll("[^0-9].*$","")):0;int bv=i<b.length?Integer.parseInt(b[i].replaceAll("[^0-9].*$","")):0;if(av>bv)return true;if(av<bv)return false;}}catch(Exception ignored){}return false;
    }
    private void showUpdateDialog(String version,String notes){
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(18),dp(8),dp(18),dp(8));
        TextView badge=new TextView(this);badge.setText("M   Mraprguild Browser  ·  v"+version);badge.setTextSize(15);badge.setTypeface(null,1);badge.setTextColor(ACCENTS[themeIndex]);badge.setPadding(dp(12),dp(10),dp(12),dp(10));badge.setBackground(roundBackground(darkMode?0xff302027:0xffffeeee,dp(14)));content.addView(badge);
        TextView summary=new TextView(this);summary.setText("A newer public version is available on GitHub.");summary.setTextSize(14);summary.setTextColor(darkMode?Color.WHITE:0xff202124);summary.setPadding(0,0,0,dp(8));content.addView(summary);
        if(!notes.isEmpty()){TextView heading=new TextView(this);heading.setText("WHAT'S NEW");heading.setTextSize(11);heading.setTypeface(null,1);heading.setTextColor(ACCENTS[themeIndex]);heading.setPadding(0,dp(12),0,dp(4));content.addView(heading);TextView detail=new TextView(this);detail.setText(notes);detail.setMaxLines(5);detail.setTextSize(12);detail.setTextColor(darkMode?0xffc4c8d0:0xff555b65);content.addView(detail);}
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Browser update available").setView(content).setPositiveButton("View update",(d,which)->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Mraprguild/Chromium-Browser/releases/tag/v"+version)));}catch(Exception e){Toast.makeText(this,"Could not open the GitHub release",Toast.LENGTH_SHORT).show();}}).setNegativeButton("Later",null).create();
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ACCENTS[themeIndex]);dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(darkMode?0xffc4c8d0:0xff555b65);
        View surface=dialog.getWindow().getDecorView();surface.setAlpha(0f);surface.setScaleX(.94f);surface.setScaleY(.94f);surface.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280).setInterpolator(new DecelerateInterpolator()).start();
    }
    private GradientDrawable roundBackground(int color,int radius){GradientDrawable drawable=new GradientDrawable();drawable.setColor(color);drawable.setCornerRadius(radius);return drawable;}
    private void addMenuTile(LinearLayout parent,String icon,String label,Runnable action){LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);tile.setPadding(dp(8),dp(12),dp(8),dp(12));tile.setBackgroundColor(darkMode?0xff20232a:0xfff1f3f5);TextView symbol=new TextView(this);symbol.setText(icon);symbol.setTextSize(22);symbol.setGravity(Gravity.CENTER);symbol.setTextColor(ACCENTS[themeIndex]);tile.addView(symbol);TextView title=new TextView(this);title.setText(label);title.setTextSize(12);title.setGravity(Gravity.CENTER);title.setTextColor(darkMode?Color.WHITE:0xff202124);tile.addView(title);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(76),1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));parent.addView(tile,lp);tile.setOnClickListener(v->action.run());}
    private void showSettings(){
        ScrollView scroll=new ScrollView(this); LinearLayout page=new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(18),dp(6),dp(18),dp(12)); scroll.addView(page);
        addSettingsSection(page,"BROWSER", "Address, search and page behavior");
        addSetting(page,"Search engine",prefs.getString("search_engine","Google"),"Choose Google, DuckDuckGo, Bing or Brave Search",this::chooseEngine);
        addSetting(page,"Home page",homePage(),"Page opened from the home button",this::editHome);
        addSetting(page,"Desktop site",prefs.getBoolean("desktop_mode",false)?"On":"Off","Request desktop user agent and desktop viewport; reloads this page",()->{boolean enabled=!prefs.getBoolean("desktop_mode",false);prefs.edit().putBoolean("desktop_mode",enabled).apply();reopenCurrent();showSettings();});
        addSetting(page,"JavaScript",prefs.getBoolean("javascript",true)?"On":"Off","Allow websites to run scripts",()->{prefs.edit().putBoolean("javascript",!prefs.getBoolean("javascript",true)).apply();reopenCurrent();showSettings();});
        addSettingsSection(page,"PRIVACY & SECURITY","Control site data and protection");
        addSetting(page,"Ad and tracker protection",prefs.getBoolean("adblock",true)?"On":"Off","GeckoView tracking protection",()->{prefs.edit().putBoolean("adblock",!prefs.getBoolean("adblock",true)).apply();reopenCurrent();showSettings();});
        addSetting(page,"Private browsing",privateMode?"On":"Off","Private session; websites and network providers can still see the connection",this::togglePrivateMode);
        addSetting(page,"Clear browsing data","History, cookies and cache","Remove stored website data",this::confirmClearData);
        addSettingsSection(page,"APPEARANCE","Make the browser yours");
        addSetting(page,"Color theme",THEMES[themeIndex],"30 free accent color themes",this::chooseTheme);
        addSetting(page,"Light or dark mode",darkMode?"Dark":"Light","Choose the browser interface appearance",this::chooseAppearance);
        addSettingsSection(page,"PERMISSIONS & DEVICE","Android controls and downloads");
        addSetting(page,"Site permissions","Location · Camera · Microphone","Review Android permission access",this::permissionStatus);
        addSetting(page,"Notifications",Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED?"Allowed":"Not allowed","Android notification permission",this::requestNotifications);
        addSetting(page,"Downloads","Android Download Manager","Downloaded files are saved to Downloads",()->Toast.makeText(this,"Downloads are handled by Android Download Manager",Toast.LENGTH_SHORT).show());
        addSetting(page,"VPN connection",wireGuardConfig==null?"Not configured":(wireGuardConnected?"Connected":"Profile imported"),"Import a WireGuard profile or open Proton VPN",this::showVpnManager);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Browser settings").setView(scroll).setPositiveButton("Done",null).create(); dialog.show();
    }
    private void addSettingsSection(LinearLayout parent,String title,String detail){TextView heading=new TextView(this);heading.setText(title);heading.setTextSize(11);heading.setTypeface(null,1);heading.setTextColor(ACCENTS[themeIndex]);heading.setPadding(dp(2),dp(16),dp(2),dp(2));parent.addView(heading);TextView sub=new TextView(this);sub.setText(detail);sub.setTextSize(12);sub.setPadding(dp(2),0,dp(2),dp(8));parent.addView(sub);}
    private void addSetting(LinearLayout parent,String title,String value,String detail,Runnable action){LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setBackgroundColor(darkMode?0xff20232a:0xffffffff);TextView name=new TextView(this);name.setText(title+"     ›");name.setTextSize(15);name.setTextColor(darkMode?Color.WHITE:0xff202124);row.addView(name);TextView state=new TextView(this);state.setText(value);state.setTextSize(13);state.setTextColor(ACCENTS[themeIndex]);row.addView(state);TextView hint=new TextView(this);hint.setText(detail);hint.setTextSize(12);hint.setTextColor(darkMode?0xffb9bec8:0xff666a73);row.addView(hint);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);parent.addView(row,lp);row.setOnClickListener(v->action.run());}
    private void chooseEngine(){int checked=0;String current=prefs.getString("search_engine","Google");for(int i=0;i<ENGINES.length;i++)if(ENGINES[i].equals(current))checked=i;new AlertDialog.Builder(this).setTitle("Search engine").setSingleChoiceItems(ENGINES,checked,(d,i)->{prefs.edit().putString("search_engine",ENGINES[i]).apply();d.dismiss();showSettings();}).setNegativeButton("Cancel",null).show();}
    private void editHome(){EditText input=new EditText(this);input.setSingleLine(true);input.setText(homePage());new AlertDialog.Builder(this).setTitle("Home page (HTTPS)").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{String value=input.getText().toString().trim();if(isHttps(value))prefs.edit().putString("home_page",value).apply();else Toast.makeText(this,"Enter a valid HTTPS address",Toast.LENGTH_SHORT).show();}).show();}
    private void chooseTheme(){ScrollView scroll=new ScrollView(this);LinearLayout choices=new LinearLayout(this);choices.setOrientation(LinearLayout.VERTICAL);scroll.addView(choices);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("30 free themes").setView(scroll).setNegativeButton("Close",null).create();for(int i=0;i<THEMES.length;i++){final int index=i;TextView row=new TextView(this);row.setText("●   "+THEMES[i]+(i==themeIndex?"   ✓":""));row.setTextColor(ACCENTS[i]);row.setTextSize(16);row.setPadding(dp(20),dp(13),dp(20),dp(13));row.setOnClickListener(v->{themeIndex=index;prefs.edit().putInt("theme_index",index).apply();applyTheme();dialog.dismiss();});choices.addView(row);}dialog.show();}
    private void chooseAppearance(){String[] options={"Dark mode","Light mode"};new AlertDialog.Builder(this).setTitle("Appearance").setSingleChoiceItems(options,darkMode?0:1,(d,i)->{darkMode=i==0;prefs.edit().putBoolean("dark_mode",darkMode).apply();applyTheme();d.dismiss();}).setNegativeButton("Close",null).show();}
    private void togglePrivateMode(){privateMode=!privateMode;prefs.edit().putBoolean("private_mode",privateMode).apply();openBrowserSession(privateMode?homePage():homePage());Toast.makeText(this,privateMode?"Private session started. Your network address is still visible to sites.":"Private session ended",Toast.LENGTH_LONG).show();applyTheme();}
    private void reopenCurrent(){String url=currentUrl();openBrowserSession(url);}
    private String currentUrl(){return address==null||address.getText().length()==0?homePage():address.getText().toString();}
    private void saveBookmark(){String url=currentUrl();Set<String> saved=new LinkedHashSet<>(prefs.getStringSet(BOOKMARKS,new LinkedHashSet<>()));saved.add(url);prefs.edit().putStringSet(BOOKMARKS,saved).apply();Toast.makeText(this,"Bookmark saved",Toast.LENGTH_SHORT).show();}
    private void showBookmarks(){List<String> list=new ArrayList<>(prefs.getStringSet(BOOKMARKS,new LinkedHashSet<>()));if(list.isEmpty()){Toast.makeText(this,"No bookmarks yet",Toast.LENGTH_SHORT).show();return;}new AlertDialog.Builder(this).setTitle("Bookmarks").setItems(list.toArray(new String[0]),(d,i)->navigate(list.get(i))).setNegativeButton("Close",null).setNeutralButton("Remove all",(d,i)->prefs.edit().remove(BOOKMARKS).apply()).show();}
    private void sharePage(){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,currentUrl());startActivity(Intent.createChooser(i,"Share page"));}
    private void confirmClearData(){new AlertDialog.Builder(this).setTitle("Clear browsing data?").setMessage("Clear GeckoView website data, cookies, cache, and current session history?").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->{if(session!=null)session.close();runtime.getStorageController().clearData(org.mozilla.geckoview.StorageController.ClearFlags.ALL).accept(value->runOnUiThread(()->{openBrowserSession(homePage());Toast.makeText(this,"Browsing data cleared",Toast.LENGTH_SHORT).show();}),error->runOnUiThread(()->Toast.makeText(this,"Could not clear all browser data",Toast.LENGTH_SHORT).show()));}).show();}
    private void permissionStatus(){String s="Location: "+allowed(Manifest.permission.ACCESS_COARSE_LOCATION)+"\nCamera: "+allowed(Manifest.permission.CAMERA)+"\nMicrophone: "+allowed(Manifest.permission.RECORD_AUDIO)+"\nNotifications: "+(Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED?"allowed":"not granted")+"\nDownloads: Android Download Manager";new AlertDialog.Builder(this).setTitle("Android permission status").setMessage(s).setPositiveButton("OK",null).show();}
    private String allowed(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED?"allowed":"not granted";}
    private void requestNotifications(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},4104);else Toast.makeText(this,"Notifications are available",Toast.LENGTH_SHORT).show();}
    private void initializeWireGuard(){
        if(wireGuardBackend==null){wireGuardBackend=new GoBackend(getApplicationContext());wireGuardTunnel=new Tunnel(){@Override public String getName(){return "MraprguildBrowser";}@Override public void onStateChange(State state){wireGuardConnected=state==State.UP;}};}
        try{String saved=readEncryptedWireGuardConfig();if(saved!=null){wireGuardConfig=Config.parse(new ByteArrayInputStream(saved.getBytes(StandardCharsets.UTF_8)));wireGuardConnected=wireGuardBackend.getState(wireGuardTunnel)==Tunnel.State.UP;}}catch(Exception e){wireGuardConfig=null;deleteFile("wireguard-profile.enc");Toast.makeText(this,"Saved VPN profile could not be opened. Import it again.",Toast.LENGTH_LONG).show();}
    }
    private void showVpnManager(){
        List<String> actions=new ArrayList<>();actions.add("Import WireGuard config");
        if(wireGuardConfig!=null)actions.add(wireGuardConnected?"Disconnect WireGuard profile":"Connect WireGuard profile");
        actions.add("Open Proton VPN app");actions.add("Android VPN settings");if(wireGuardConfig!=null)actions.add("Forget saved profile");
        String status=wireGuardConfig==null?"No WireGuard profile imported.":(wireGuardConnected?"WireGuard profile connected.":"WireGuard profile ready.");
        new AlertDialog.Builder(this).setTitle("VPN connection").setMessage(status+"\n\nWireGuard routes device traffic through Android's VPN while connected.").setItems(actions.toArray(new String[0]),(d,i)->{
            String action=actions.get(i);if(action.equals("Import WireGuard config"))pickWireGuardConfig();else if(action.equals("Connect WireGuard profile"))requestWireGuardConnect();else if(action.equals("Disconnect WireGuard profile"))disconnectWireGuard();else if(action.equals("Open Proton VPN app"))openProtonVpn();else if(action.equals("Android VPN settings"))openVpnSettings();else if(action.equals("Forget saved profile"))forgetWireGuardConfig();
        }).setNegativeButton("Close",null).show();
    }
    private void pickWireGuardConfig(){Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.addCategory(Intent.CATEGORY_OPENABLE);pick.setType("*/*");try{startActivityForResult(pick,REQUEST_IMPORT_WG_CONFIG);}catch(Exception e){Toast.makeText(this,"Could not open the file picker",Toast.LENGTH_SHORT).show();}}
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==REQUEST_IMPORT_WG_CONFIG&&resultCode==RESULT_OK&&data!=null&&data.getData()!=null){
            try(InputStream input=getContentResolver().openInputStream(data.getData())){if(input==null)throw new IllegalStateException("File unavailable");Config parsed=Config.parse(input);writeEncryptedWireGuardConfig(parsed.toWgQuickString());wireGuardConfig=parsed;wireGuardConnected=false;Toast.makeText(this,"WireGuard profile imported and encrypted on this device",Toast.LENGTH_LONG).show();showVpnManager();}
            catch(Exception e){Toast.makeText(this,"Could not import this WireGuard profile. Check the config file.",Toast.LENGTH_LONG).show();}
        }else if(requestCode==REQUEST_WG_PERMISSION&&wireGuardConfig!=null){if(resultCode==RESULT_OK)connectWireGuard();else Toast.makeText(this,"Android VPN permission was not granted",Toast.LENGTH_SHORT).show();}
    }
    private void requestWireGuardConnect(){if(wireGuardConfig==null){pickWireGuardConfig();return;}Intent permission=VpnService.prepare(this);if(permission!=null){try{startActivityForResult(permission,REQUEST_WG_PERMISSION);}catch(Exception e){Toast.makeText(this,"Could not request Android VPN permission",Toast.LENGTH_SHORT).show();}}else connectWireGuard();}
    private void connectWireGuard(){if(wireGuardConfig==null)return;Config config=wireGuardConfig;new Thread(()->{try{wireGuardBackend.setState(wireGuardTunnel,Tunnel.State.UP,config);wireGuardConnected=true;runOnUiThread(()->Toast.makeText(this,"WireGuard VPN connected",Toast.LENGTH_LONG).show());}catch(Exception e){wireGuardConnected=false;runOnUiThread(()->new AlertDialog.Builder(this).setTitle("VPN connection failed").setMessage("Android could not start this WireGuard profile. Check the config, network and VPN permissions, then try again.").setPositiveButton("OK",null).show());}} ,"browser-wireguard-connect").start();}
    private void disconnectWireGuard(){new Thread(()->{try{wireGuardBackend.setState(wireGuardTunnel,Tunnel.State.DOWN,null);wireGuardConnected=false;runOnUiThread(()->Toast.makeText(this,"WireGuard VPN disconnected",Toast.LENGTH_SHORT).show());}catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Could not disconnect WireGuard VPN",Toast.LENGTH_LONG).show());}},"browser-wireguard-disconnect").start();}
    private void forgetWireGuardConfig(){if(wireGuardConnected){Toast.makeText(this,"Disconnect the VPN before removing its profile",Toast.LENGTH_LONG).show();return;}wireGuardConfig=null;deleteFile("wireguard-profile.enc");Toast.makeText(this,"Saved VPN profile removed",Toast.LENGTH_SHORT).show();}
    private SecretKey getWireGuardKey() throws Exception{KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);if(store.containsAlias(WG_KEY_ALIAS))return ((KeyStore.SecretKeyEntry)store.getEntry(WG_KEY_ALIAS,null)).getSecretKey();KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");generator.init(new KeyGenParameterSpec.Builder(WG_KEY_ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());return generator.generateKey();}
    private void writeEncryptedWireGuardConfig(String raw) throws Exception{Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,getWireGuardKey());byte[] iv=cipher.getIV(),encrypted=cipher.doFinal(raw.getBytes(StandardCharsets.UTF_8));try(DataOutputStream out=new DataOutputStream(openFileOutput("wireguard-profile.enc",MODE_PRIVATE))){out.writeInt(iv.length);out.write(iv);out.write(encrypted);}}
    private String readEncryptedWireGuardConfig() throws Exception{try(FileInputStream file=openFileInput("wireguard-profile.enc");DataInputStream in=new DataInputStream(file);ByteArrayOutputStream encrypted=new ByteArrayOutputStream()){int ivLength=in.readInt();if(ivLength<12||ivLength>16)throw new IllegalStateException("Bad encrypted profile");byte[] iv=new byte[ivLength];in.readFully(iv);byte[] buffer=new byte[4096];int n;while((n=in.read(buffer))!=-1)encrypted.write(buffer,0,n);Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,getWireGuardKey(),new GCMParameterSpec(128,iv));return new String(cipher.doFinal(encrypted.toByteArray()),StandardCharsets.UTF_8);}catch(java.io.FileNotFoundException e){return null;}}
    private void openProtonVpn(){
        Intent launch=getPackageManager().getLaunchIntentForPackage(PROTON_VPN_PACKAGE);
        if(launch!=null){try{startActivity(launch);Toast.makeText(this,"Connect Proton VPN; Android routes browser traffic through the active system VPN",Toast.LENGTH_LONG).show();return;}catch(Exception ignored){}}
        new AlertDialog.Builder(this).setTitle("Proton VPN isn't installed").setMessage("Install Proton VPN, sign in and connect. Android will then route Mraprguild Browser traffic through its active VPN connection.")
            .setPositiveButton("Get Proton VPN",(d,w)->openExternal("https://protonvpn.com/download-android"))
            .setNeutralButton("Android VPN settings",(d,w)->openVpnSettings()).setNegativeButton("Cancel",null).show();
    }
    private void openVpnSettings(){try{startActivity(new Intent(Settings.ACTION_VPN_SETTINGS));}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}}
    private void openExternal(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,"Could not open the link",Toast.LENGTH_SHORT).show();}}
    private void download(String url,String mime){if(url==null)return;try{DownloadManager.Request request=new DownloadManager.Request(Uri.parse(url));request.setTitle(Uri.parse(url).getLastPathSegment()==null?"Download":Uri.parse(url).getLastPathSegment());request.setMimeType(mime);request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);request.setDestinationInExternalPublicDir(android.os.Environment.DIRECTORY_DOWNLOADS,requestTitle(url));((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(request);Toast.makeText(this,"Download started",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Could not start download",Toast.LENGTH_SHORT).show();}}
    private String requestTitle(String url){String name=Uri.parse(url).getLastPathSegment();return name==null||name.isEmpty()?"download":name;}
    private void showAbout(){new AlertDialog.Builder(this).setTitle("Mraprguild Browser 1.3.7").setMessage("Native Android browser powered by Mozilla GeckoView. Includes 30 free themes, light and dark appearance, desktop site mode, private browsing, search engines, tracking protection, bookmarks, downloads, Proton VPN app shortcut and optional WireGuard tunnel profiles encrypted on this device.").setPositiveButton("OK",null).show();}

    private void applyTheme(){if(root==null)return;int bg=darkMode?0xff111318:0xfff4f5f7;int panel=darkMode?0xff20232a:0xffffffff;int text=darkMode?Color.WHITE:0xff202124;int soft=darkMode?0xff30343c:0xffe7e9ed;int accent=ACCENTS[themeIndex];root.setBackgroundColor(bg);top.setBackgroundColor(panel);address.setTextColor(text);address.setHintTextColor(darkMode?0xffb9bec8:0xff666a73);address.setHint(privateMode?"Private search or website":"Search or enter website");address.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));bottom.setBackgroundColor(panel);privateBadge.setVisibility(privateMode?View.VISIBLE:View.GONE);privateBadge.setBackgroundColor(soft);privateBadge.setTextColor(accent);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));getWindow().setStatusBarColor(panel);getWindow().setNavigationBarColor(panel);getWindow().getDecorView().setSystemUiVisibility(darkMode?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
    private Button smallButton(String label){Button b=new Button(this);b.setText(label);b.setTextSize(21);b.setPadding(0,0,0,0);b.setMinWidth(0);b.setMinimumWidth(0);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.TRANSPARENT));return b;}
    private Button actionButton(String title,Runnable action){Button b=smallButton(title);b.setTextSize(23);b.setContentDescription(title.equals("‹")?"Go back":title.equals("›")?"Go forward":title.equals("⌂")?"Home":"Reload page");b.setOnClickListener(v->action.run());return b;}
    private LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,dp(52),1);}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}

    @Override public void onBackPressed(){if(canBack)session.goBack();else super.onBackPressed();}
    @Override public Object onRetainNonConfigurationInstance(){return privateMode?null:currentUrl();}
    @Override protected void onDestroy(){if(pendingAndroidPermission!=null){pendingAndroidPermission.reject();pendingAndroidPermission=null;}if(session!=null){try{session.close();}catch(Exception ignored){}}if(runtime!=null)runtime.shutdown();super.onDestroy();}
}
