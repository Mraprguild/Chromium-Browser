package online.mraprguild.chromiumbrowser;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.database.Cursor;
import android.app.Dialog;
import android.content.Intent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Environment;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Switch;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.text.util.Linkify;
import android.text.method.LinkMovementMethod;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.util.LruCache;
import android.widget.Toast;

import org.mozilla.geckoview.AllowOrDeny;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.MediaSession;

import java.net.URLEncoder;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.json.JSONObject;
import org.json.JSONArray;

public class MainActivity extends Activity {
    private static final String PREFS="browser_settings", BOOKMARKS="bookmarks";
    private static final String DEFAULT_HOME="";
    private static final String LATEST_RELEASE_API="https://api.github.com/repos/Mraprguild/Chromium-Browser/releases/latest";
    private static final String NEWS_BACKEND_URL="https://mraprguild-safe-browsing.mraprguild-cloud-sync.workers.dev/news";
    private static final String APP_VERSION="1.3.35";
    private static final int REQUEST_INITIAL_SETUP=4105;
    private static final String[] DNS_NAMES={"System DNS","Google","Control D","Quad9","OpenDNS Home","Cloudflare","AdGuard DNS","CleanBrowsing","Custom DoH","uBlockDNS"};
    private static final String[] DNS_PRIMARY={"Automatic","8.8.8.8","76.76.2.0","9.9.9.9","208.67.222.222","1.1.1.1","94.140.14.14","185.228.168.9","Custom URL","Profile DoH URL"};
    private static final String[] DNS_SECONDARY={"Automatic","8.8.4.4","76.76.10.0","149.112.112.112","208.67.220.220","1.0.0.1","94.140.15.15","185.228.169.9","User configured","Per-device profile"};
    private static final String[] DNS_DOH={"","https://dns.google/dns-query","https://freedns.controld.com/p0","https://dns.quad9.net/dns-query","https://dns.opendns.com/dns-query","https://cloudflare-dns.com/dns-query","https://dns.adguard-dns.com/dns-query","https://doh.cleanbrowsing.org/doh/security-filter/","",""};
    private static final String[] ENGINES={"Google","DuckDuckGo","Bing","Brave Search","Gemini Web"};
    private static final String[] THEMES={"Crimson","Ruby","Rose","Coral","Amber","Sunset","Gold","Lime","Forest","Emerald","Mint","Teal","Ocean","Cyan","Sky","Azure","Indigo","Violet","Amethyst","Purple","Fuchsia","Magenta","Berry","Slate","Graphite","Silver","Chocolate","Copper","Arctic","Neon"};
    private static final int[] ACCENTS={0xffe53935,0xffd32f2f,0xffec407a,0xffff7043,0xffffa000,0xffff5722,0xffc0a000,0xff8bc34a,0xff2e7d32,0xff00897b,0xff26a69a,0xff009688,0xff1976d2,0xff00acc1,0xff29b6f6,0xff0288d1,0xff3949ab,0xff5e35b1,0xff7e57c2,0xff8e24aa,0xffd81b60,0xffab47bc,0xffad1457,0xff607d8b,0xff455a64,0xff90a4ae,0xff795548,0xffbf6b3b,0xff80cbc4,0xff00e5ff};

    private SharedPreferences prefs;
    private GeckoRuntime runtime;
    private GeckoSession session;
    private final ArrayList<BrowserTab> browserTabs=new ArrayList<>();
    private BrowserTab activeBrowserTab;
    private long nextTabId=1;
    private Button tabsAction;
    private Dialog tabsDialog;
    private android.media.session.MediaSession systemMediaSession;
    private static MediaSession activeWebMediaSession;
    private boolean webMediaPlaying;
    private String browserPageTitle="Web media";
    private GeckoView geckoView;
    private EditText address;
    private ProgressBar progress;
    private LinearLayout root, top, bottom, addressShell;
    private Button backAction, forwardAction, reloadAction;
    private FrameLayout browserSurface;
    private ScrollView startPageView;
    private LinearLayout startPageRoot, startShortcutGrid;
    private TextView privateBadge;
    private Dialog settingsDialog;
    private boolean privateMode, darkMode, canBack, canForward;
    private int themeIndex;
    private GeckoSession.PermissionDelegate.Callback pendingAndroidPermission;
    private String[] pendingPermissions;
    private BroadcastReceiver updateDownloadReceiver;
    private boolean updateReceiverRegistered, activityResumed;
    private Dialog downloadsDialog;
    private LinearLayout downloadsList;
    private TextView downloadsSummary, downloadsEmpty;
    private final Handler downloadsHandler=new Handler(Looper.getMainLooper());
    private Runnable downloadsRefreshTask;
    private final Map<Long,DownloadProgressRow> downloadRows=new LinkedHashMap<>();
    private final Map<String,Bitmap> shortcutFaviconCache=new LinkedHashMap<>();
    private volatile boolean updateCheckInProgress;
    private boolean updateDialogShown;
    private String pendingUpdateVersion="",pendingUpdateNotes="";
    private boolean videoFullscreen;
    private int previousRequestedOrientation, previousSystemUiVisibility;
    private float previousWindowBrightness=-1f;
    private FrameLayout fullscreenLayer;
    private VerticalMediaSlider volumeSlider, brightnessSlider;
    private android.media.AudioManager audioManager;
    private LinearLayout newsContainer;
    private final List<JSONObject> newsArticles=new ArrayList<>();
    private boolean newsLoading;
    private long newsFetchedAt;
    private String newsError="";

    private final class VerticalMediaSlider extends View {
        interface Listener { void onProgress(int value); }
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String glyph;
        private final Listener listener;
        private int value=50;
        private final int accent;
        VerticalMediaSlider(Context context,String glyph,int accent,int initial,Listener listener){super(context);this.glyph=glyph;this.accent=accent;this.value=Math.max(0,Math.min(100,initial));this.listener=listener;setContentDescription(glyph.equals("☼")?"Screen brightness":"Media volume");setFocusable(true);}
        void setValue(int next){value=Math.max(0,Math.min(100,next));invalidate();}
        private void updateAt(float y){float top=dp(42),bottom=getHeight()-dp(40);int next=Math.round(100f*(bottom-y)/Math.max(1f,bottom-top));next=Math.max(0,Math.min(100,next));if(next!=value){value=next;invalidate();if(listener!=null)listener.onProgress(value);}}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight(),cx=w/2f,top=dp(50),bottom=h-dp(46);paint.setColor(0xf222252c);paint.setStyle(Paint.Style.FILL);canvas.drawRoundRect(new RectF(0,0,w,h),dp(24),dp(24),paint);paint.setColor(Color.WHITE);paint.setTextSize(dp(20));paint.setTextAlign(Paint.Align.CENTER);canvas.drawText(glyph,cx,dp(27),paint);paint.setTextSize(dp(8));canvas.drawText(glyph.equals("☼")?"BRIGHT":"VOLUME",cx,dp(42),paint);paint.setColor(0x88ffffff);canvas.drawRoundRect(new RectF(cx-dp(4),top,cx+dp(4),bottom),dp(4),dp(4),paint);float thumbY=bottom-(bottom-top)*value/100f;paint.setColor(accent);canvas.drawRoundRect(new RectF(cx-dp(4),thumbY,cx+dp(4),bottom),dp(4),dp(4),paint);canvas.drawCircle(cx,thumbY,dp(10),paint);paint.setColor(Color.WHITE);paint.setTextSize(dp(10));canvas.drawText(value+"%",cx,h-dp(15),paint);}
        @Override public boolean onTouchEvent(android.view.MotionEvent event){if(event.getAction()==android.view.MotionEvent.ACTION_DOWN||event.getAction()==android.view.MotionEvent.ACTION_MOVE){updateAt(event.getY());return true;}if(event.getAction()==android.view.MotionEvent.ACTION_UP){updateAt(event.getY());performClick();return true;}return true;}
        @Override public boolean performClick(){super.performClick();return true;}
    }

    private static final class BrowserTab {
        final long id;
        GeckoSession session;
        String url="about:blank";
        String title="New tab";
        boolean privateMode,canGoBack,canGoForward;
        BrowserTab(long id,boolean privateMode){this.id=id;this.privateMode=privateMode;}
    }
    private final ExecutorService newsImageExecutor=Executors.newFixedThreadPool(3);
    private final LruCache<String,Bitmap> newsImageCache=new LruCache<String,Bitmap>(12*1024){@Override protected int sizeOf(String key,Bitmap value){return Math.max(1,value.getByteCount()/1024);}};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=getSharedPreferences(PREFS,MODE_PRIVATE);
        clearLegacyGeminiApiKey();
        if("Gemini AI".equals(prefs.getString("search_engine","Google")))prefs.edit().putString("search_engine","Gemini Web").apply();
        registerUpdateDownloadReceiver();
        privateMode=prefs.getBoolean("private_mode",false);
        darkMode=isSystemDarkMode();
        prefs.edit().remove("dark_mode").apply();
        themeIndex=Math.max(0,Math.min(THEMES.length-1,prefs.getInt("theme_index",0)));
        runtime=GeckoRuntime.create(this,buildRuntimeSettings());
        purgeRetiredTunnelData();
        buildInterface();
        openBrowserSession(null);
        new Handler(Looper.getMainLooper()).postDelayed(this::showInitialPermissionSetup,900);
        new Handler(Looper.getMainLooper()).postDelayed(this::checkForUpdate,6500);
    }

    private int dnsProviderIndex(String name){for(int i=0;i<DNS_NAMES.length;i++)if(DNS_NAMES[i].equals(name))return i;return 0;}
    private boolean isCustomDns(int index){return index>=DNS_NAMES.length-2;}
    private boolean isUblockDns(int index){return index>=0&&index<DNS_NAMES.length&&"uBlockDNS".equals(DNS_NAMES[index]);}
    private String dnsResolverUrl(int index){if(isUblockDns(index))return prefs.getString("ublockdns_doh","").trim();if(isCustomDns(index))return prefs.getString("custom_dns_doh","").trim();return index==0?"":DNS_DOH[index];}
    private boolean validCustomDns(String endpoint){
        try{Uri uri=Uri.parse(endpoint.trim());return "https".equalsIgnoreCase(uri.getScheme())&&uri.getHost()!=null&&!uri.getHost().isEmpty();}catch(Exception e){return false;}
    }
    private boolean validUblockDns(String endpoint){try{Uri uri=Uri.parse(endpoint.trim());return "https".equalsIgnoreCase(uri.getScheme())&&"my.ublockdns.com".equalsIgnoreCase(uri.getHost())&&uri.getPath()!=null&&uri.getPath().length()>1&&uri.getUserInfo()==null&&uri.getQuery()==null&&uri.getFragment()==null;}catch(Exception e){return false;}}
    private GeckoRuntimeSettings buildRuntimeSettings(){
        int index=dnsProviderIndex(prefs.getString("dns_provider","System DNS"));String url=dnsResolverUrl(index);
        GeckoRuntimeSettings.Builder builder=new GeckoRuntimeSettings.Builder();
        if(url.isEmpty())builder.trustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_OFF);
        else builder.trustedRecursiveResolverUri(url).trustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_ONLY);
        return builder.build();
    }
    private void applyDnsProvider(String name){
        if(runtime==null)return;int index=dnsProviderIndex(name);String url=dnsResolverUrl(index);GeckoRuntimeSettings settings=runtime.getSettings();
        if(url.isEmpty())settings.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_OFF);
        else settings.setTrustedRecursiveResolverUri(url).setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_ONLY);
        if(session!=null)session.loadUri(currentUrl());
    }
    private void showCustomDnsDialog(String provider){
        boolean ublock="uBlockDNS".equals(provider);String prefKey=ublock?"ublockdns_doh":"custom_dns_doh";
        EditText endpoint=new EditText(this);endpoint.setSingleLine(true);endpoint.setTextSize(15);endpoint.setHint(ublock?"https://my.ublockdns.com/device-name":"https://dns.example/dns-query");endpoint.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);endpoint.setText(prefs.getString(prefKey,""));endpoint.setPadding(dp(14),dp(12),dp(14),dp(12));
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),dp(8),dp(20),dp(4));TextView note=new TextView(this);note.setText(ublock?"Create a device profile at ublockdns.com, then paste that device’s DNS-over-HTTPS URL here. DNS requests from this browser will be sent to uBlockDNS; its dashboard keeps DNS query history according to its privacy policy. This configures this browser only, not Android or other apps.":"Enter a secure HTTPS DNS-over-HTTPS endpoint. This setting affects browser lookups only.");note.setTextSize(13);note.setTextColor(darkMode?0xffc4c8d0:0xff555b65);note.setPadding(0,0,0,dp(10));body.addView(note);body.addView(endpoint);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(ublock?"Connect uBlockDNS":"Custom DNS-over-HTTPS").setView(body).setNegativeButton("Cancel",null).setPositiveButton("Save",null);
        if(ublock)builder.setNeutralButton("Open setup",(d,w)->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://ublockdns.com")));}catch(Exception ignored){}});
        AlertDialog dialog=builder.create();dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String value=endpoint.getText().toString().trim();boolean valid=ublock?validUblockDns(value):validCustomDns(value);if(!valid){endpoint.setError(ublock?"Paste the HTTPS device URL from my.ublockdns.com":"Enter a valid HTTPS DoH URL");return;}prefs.edit().putString(prefKey,value).putString("dns_provider",provider).apply();applyDnsProvider(provider);dialog.dismiss();refreshSettingsIfVisible();Toast.makeText(this,ublock?"uBlockDNS connected for this browser":"Custom browser DNS saved",Toast.LENGTH_SHORT).show();}));
        dialog.setOnDismissListener(d->updateDialogShown=false);
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ACCENTS[themeIndex]);
    }
    private void showDnsProviderPicker(){
        int selected=dnsProviderIndex(prefs.getString("dns_provider","System DNS"));
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(16),dp(4),dp(16),dp(8));
        TextView intro=new TextView(this);intro.setText("Choose DNS for this browser. The uBlockDNS option uses your personal device profile. Android and other apps keep their current DNS.");intro.setTextSize(13);intro.setTextColor(darkMode?0xffc4c8d0:0xff555b65);intro.setPadding(dp(4),dp(4),dp(4),dp(12));body.addView(intro);
        ScrollView scroll=new ScrollView(this);LinearLayout options=new LinearLayout(this);options.setOrientation(LinearLayout.VERTICAL);scroll.addView(options);body.addView(scroll,new LinearLayout.LayoutParams(-1,dp(390)));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("DNS provider").setView(body).setNegativeButton("Cancel",null).create();
        for(int i=0;i<DNS_NAMES.length;i++){
            final int index=i;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));row.setBackground(roundBackground(darkMode?0xff20232a:Color.WHITE,dp(14)));
            LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);TextView name=new TextView(this);name.setText(DNS_NAMES[i]+(i==selected?"   ✓":""));name.setTextSize(14);name.setTypeface(null,1);name.setTextColor(i==selected?ACCENTS[themeIndex]:(darkMode?Color.WHITE:0xff202124));copy.addView(name);
            String detail=i==0?"Use Android's automatic DNS":(isUblockDns(i)?(prefs.getString("ublockdns_doh","").isEmpty()?"Add a device profile DoH URL":"Profile URL configured · DNS-level ad and tracker blocking"):(isCustomDns(i)?(prefs.getString("custom_dns_doh","").isEmpty()?"Set a custom HTTPS DoH URL":prefs.getString("custom_dns_doh","")):("Primary  "+DNS_PRIMARY[i]+"     Secondary  "+DNS_SECONDARY[i])));
            TextView ips=new TextView(this);ips.setText(detail);ips.setTextSize(11);ips.setTextColor(darkMode?0xffb5bbc6:0xff646b77);copy.addView(ips);row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));TextView check=new TextView(this);check.setText(i==selected?"●":"○");check.setTextSize(18);check.setTextColor(ACCENTS[themeIndex]);row.addView(check);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);options.addView(row,lp);
            row.setOnClickListener(v->{if(isCustomDns(index)){String choice=DNS_NAMES[index];dialog.dismiss();new Handler(Looper.getMainLooper()).postDelayed(()->showCustomDnsDialog(choice),120);return;}String choice=DNS_NAMES[index];prefs.edit().putString("dns_provider",choice).apply();applyDnsProvider(choice);dialog.dismiss();refreshSettingsIfVisible();Toast.makeText(this,choice.equals("System DNS")?"Using Android system DNS":"Browser DNS set to "+choice,Toast.LENGTH_SHORT).show();});
        }
        dialog.show();
    }

    private boolean isSystemDarkMode(){return (getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}

    private void buildInterface() {
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(12),dp(7),dp(8),dp(7));
        ImageView brand=new ImageView(this);brand.setImageResource(R.mipmap.ic_browser);brand.setScaleType(ImageView.ScaleType.FIT_CENTER);brand.setPadding(dp(2),dp(3),dp(2),dp(3));brand.setContentDescription("Mraprguild Browser logo");
        top.addView(brand,new LinearLayout.LayoutParams(dp(36),dp(42)));
        addressShell=new LinearLayout(this);addressShell.setGravity(Gravity.CENTER_VERTICAL);addressShell.setPadding(dp(13),0,dp(12),0);
        TextView siteIcon=new TextView(this);siteIcon.setText("◉");siteIcon.setTextSize(16);siteIcon.setTextColor(0xffe53935);siteIcon.setGravity(Gravity.CENTER);siteIcon.setContentDescription("Website address");addressShell.addView(siteIcon,new LinearLayout.LayoutParams(dp(24),dp(42)));
        address=new EditText(this);address.setSingleLine(true);address.setTextSize(15);address.setSelectAllOnFocus(true);address.setPadding(dp(8),0,dp(2),0);address.setBackgroundColor(Color.TRANSPARENT);address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_GO||(event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER)){
                navigate(address.getText().toString());((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);address.clearFocus();return true;
            }return false;
        });
        addressShell.addView(address,new LinearLayout.LayoutParams(0,dp(42),1));LinearLayout.LayoutParams shellLp=new LinearLayout.LayoutParams(0,dp(44),1);shellLp.setMargins(dp(8),0,dp(4),0);top.addView(addressShell,shellLp);
        Button menu=smallButton("⋮");menu.setContentDescription("Browser menu and settings");menu.setOnClickListener(v->showMenu());top.addView(menu,new LinearLayout.LayoutParams(dp(42),dp(44)));
        root.addView(top);
        privateBadge=new TextView(this);privateBadge.setText("  PRIVATE BROWSING  ·  session data is not saved  ");privateBadge.setTextSize(11);privateBadge.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(privateBadge,new LinearLayout.LayoutParams(-1,dp(26)));
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        browserSurface=new FrameLayout(this);geckoView=new GeckoView(this);browserSurface.addView(geckoView,new FrameLayout.LayoutParams(-1,-1));startPageView=new ScrollView(this);startPageView.setFillViewport(true);startPageView.setClipToPadding(false);startPageView.setVerticalScrollBarEnabled(false);startPageRoot=new LinearLayout(this);startPageRoot.setOrientation(LinearLayout.VERTICAL);startPageRoot.setPadding(dp(20),dp(20),dp(20),dp(24));startPageView.addView(startPageRoot);browserSurface.addView(startPageView,new FrameLayout.LayoutParams(-1,-1));fullscreenLayer=new FrameLayout(this);fullscreenLayer.setVisibility(View.GONE);browserSurface.addView(fullscreenLayer,new FrameLayout.LayoutParams(-1,-1));buildFullscreenControls();root.addView(browserSurface,new LinearLayout.LayoutParams(-1,0,1));renderStartPage();
        bottom=new LinearLayout(this);bottom.setGravity(Gravity.CENTER);bottom.setPadding(dp(14),dp(2),dp(14),dp(2));
        backAction=actionButton("‹",this::navigateBack);forwardAction=actionButton("›",this::navigateForward);reloadAction=actionButton("↻",this::reloadCurrentPage);
        tabsAction=actionButton("▢ 1",this::showTabs);tabsAction.setTextSize(14);tabsAction.setContentDescription("Open tabs");
        bottom.addView(backAction,weight());bottom.addView(forwardAction,weight());bottom.addView(tabsAction,weight());bottom.addView(actionButton("⇩",this::showDownloadManager),weight());bottom.addView(actionButton("⌂",this::goHome),weight());bottom.addView(reloadAction,weight());
        root.addView(bottom,new LinearLayout.LayoutParams(-1,dp(56)));
        setContentView(root);applyTheme();
    }

    private void buildFullscreenControls(){
        audioManager=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);
        int max=audioManager==null?15:Math.max(1,audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC));
        int current=audioManager==null?7:audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC);
        volumeSlider=new VerticalMediaSlider(this,"♪",ACCENTS[themeIndex],Math.round(100f*current/max),value->{if(audioManager!=null){int maxVolume=audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC,Math.round(maxVolume*value/100f),0);}});
        volumeSlider.setElevation(dp(8));FrameLayout.LayoutParams volumeLp=new FrameLayout.LayoutParams(dp(64),dp(220),Gravity.RIGHT|Gravity.CENTER_VERTICAL);volumeLp.rightMargin=dp(12);fullscreenLayer.addView(volumeSlider,volumeLp);
        float initialBrightness=currentWindowBrightness();brightnessSlider=new VerticalMediaSlider(this,"☼",ACCENTS[themeIndex],Math.round(initialBrightness*100f),value->{WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=value/100f;getWindow().setAttributes(p);});
        brightnessSlider.setElevation(dp(8));FrameLayout.LayoutParams brightnessLp=new FrameLayout.LayoutParams(dp(64),dp(220),Gravity.LEFT|Gravity.CENTER_VERTICAL);brightnessLp.leftMargin=dp(12);fullscreenLayer.addView(brightnessSlider,brightnessLp);
    }
    private float currentWindowBrightness(){float b=getWindow().getAttributes().screenBrightness;if(b>=0f)return Math.max(0f,Math.min(1f,b));try{return Math.max(0f,Math.min(1f,android.provider.Settings.System.getInt(getContentResolver(),android.provider.Settings.System.SCREEN_BRIGHTNESS,140)/255f));}catch(Exception ignored){return 0.55f;}}
    private void enterVideoFullscreen(){
        if(videoFullscreen||fullscreenLayer==null)return;videoFullscreen=true;previousRequestedOrientation=getRequestedOrientation();previousSystemUiVisibility=getWindow().getDecorView().getSystemUiVisibility();previousWindowBrightness=getWindow().getAttributes().screenBrightness;
        if(prefs.getBoolean("video_auto_rotate",true))setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
        top.setVisibility(View.GONE);bottom.setVisibility(View.GONE);privateBadge.setVisibility(View.GONE);progress.setVisibility(View.GONE);
        attachFullscreenOverlay();fullscreenLayer.setVisibility(View.VISIBLE);fullscreenLayer.setBackgroundColor(Color.TRANSPARENT);fullscreenLayer.setElevation(dp(100));fullscreenLayer.bringToFront();volumeSlider.setVisibility(View.VISIBLE);brightnessSlider.setVisibility(View.VISIBLE);volumeSlider.invalidate();brightnessSlider.setValue(Math.round(currentWindowBrightness()*100f));fullscreenLayer.post(this::resizeFullscreenSliders);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
    private void attachFullscreenOverlay(){
        if(fullscreenLayer==null)return;
        android.view.ViewGroup decor=(android.view.ViewGroup)getWindow().getDecorView();
        android.view.ViewParent current=fullscreenLayer.getParent();
        if(current==decor)return;
        if(current instanceof android.view.ViewGroup)((android.view.ViewGroup)current).removeView(fullscreenLayer);
        decor.addView(fullscreenLayer,new FrameLayout.LayoutParams(-1,-1));
    }
    private void detachFullscreenOverlay(){
        if(fullscreenLayer==null||browserSurface==null)return;
        android.view.ViewParent current=fullscreenLayer.getParent();
        if(current==browserSurface)return;
        if(current instanceof android.view.ViewGroup)((android.view.ViewGroup)current).removeView(fullscreenLayer);
        browserSurface.addView(fullscreenLayer,new FrameLayout.LayoutParams(-1,-1));
        fullscreenLayer.setElevation(0f);
    }
    private void resizeFullscreenSliders(){
        if(!videoFullscreen||fullscreenLayer==null||volumeSlider==null||brightnessSlider==null)return;
        int available=fullscreenLayer.getHeight();
        if(available<=0)return;
        int h=Math.max(dp(220),Math.min(available-dp(48),dp(500)));
        android.view.ViewGroup.LayoutParams volume=volumeSlider.getLayoutParams(),brightness=brightnessSlider.getLayoutParams();
        if(volume!=null){volume.height=h;volumeSlider.setLayoutParams(volume);}
        if(brightness!=null){brightness.height=h;brightnessSlider.setLayoutParams(brightness);}
    }
    private void exitVideoFullscreen(boolean notifyPage){
        if(!videoFullscreen)return;videoFullscreen=false;if(notifyPage&&session!=null)try{session.exitFullScreen();}catch(Exception ignored){}
        if(fullscreenLayer!=null){fullscreenLayer.setVisibility(View.GONE);detachFullscreenOverlay();}top.setVisibility(View.VISIBLE);bottom.setVisibility(View.VISIBLE);privateBadge.setVisibility(privateMode?View.VISIBLE:View.GONE);
        getWindow().getDecorView().setSystemUiVisibility(previousSystemUiVisibility);WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=previousWindowBrightness;getWindow().setAttributes(p);setRequestedOrientation(previousRequestedOrientation);previousWindowBrightness=-1f;
    }

    private void renderStartPage(){
        if(startPageRoot==null)return;startPageRoot.removeAllViews();startPageRoot.setBackground(toolbarArtwork());
        LinearLayout sectionHeader=new LinearLayout(this);sectionHeader.setGravity(Gravity.CENTER_VERTICAL);TextView section=new TextView(this);section.setText("QUICK ACCESS");section.setTextSize(11);section.setTypeface(null,1);section.setLetterSpacing(0.13f);section.setTextColor(darkMode?0xffe7e9ee:0xff434852);sectionHeader.addView(section,new LinearLayout.LayoutParams(0,-2,1));TextView add=new TextView(this);add.setText("＋  Add shortcut");add.setTextSize(12);add.setTypeface(null,1);add.setTextColor(ACCENTS[themeIndex]);add.setPadding(dp(8),dp(5),dp(3),dp(5));sectionHeader.addView(add);add.setOnClickListener(v->showAddHomeShortcut());LinearLayout.LayoutParams sectionLp=new LinearLayout.LayoutParams(-1,-2);sectionLp.bottomMargin=dp(7);startPageRoot.addView(sectionHeader,sectionLp);
        startShortcutGrid=new LinearLayout(this);startShortcutGrid.setOrientation(LinearLayout.VERTICAL);startPageRoot.addView(startShortcutGrid,new LinearLayout.LayoutParams(-1,-2));populateStartShortcuts();

        newsContainer=new LinearLayout(this);newsContainer.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams newsLp=new LinearLayout.LayoutParams(-1,-2);newsLp.topMargin=dp(16);startPageRoot.addView(newsContainer,newsLp);loadWorldNews(false);
        TextView footer=new TextView(this);footer.setText("PRIVATE BROWSING IS AVAILABLE FROM THE TOOLS MENU");footer.setTextSize(9);footer.setLetterSpacing(0.06f);footer.setTextColor(darkMode?0xff8f96a1:0xff848b96);footer.setGravity(Gravity.CENTER);footer.setPadding(dp(8),dp(12),dp(8),dp(6));startPageRoot.addView(footer);
        startPageView.setVisibility(View.GONE);
    }

    private void loadWorldNews(boolean force){
        if(newsContainer==null)return;
        if(newsLoading){renderWorldNewsContent();return;}
        if(!force&&newsFetchedAt>0&&System.currentTimeMillis()-newsFetchedAt<30*60*1000L){renderWorldNewsContent();return;}
        newsLoading=true;newsError="";renderWorldNewsContent();
        new Thread(()->{
            HttpURLConnection connection=null;ArrayList<JSONObject> found=new ArrayList<>();String error="";
            try{
                String endpoint=prefs.getString("news_backend_url",NEWS_BACKEND_URL).trim();
                if(!isHttps(endpoint))throw new IllegalArgumentException("news_backend_invalid");
                connection=(HttpURLConnection)new URL(endpoint).openConnection();connection.setRequestMethod("GET");connection.setConnectTimeout(7000);connection.setReadTimeout(9000);connection.setRequestProperty("Accept","application/json");
                int status=connection.getResponseCode();InputStream stream=status>=200&&status<300?connection.getInputStream():connection.getErrorStream();
                StringBuilder body=new StringBuilder();if(stream!=null)try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null&&body.length()<500000)body.append(line);}
                if(status<200||status>=300){JSONObject failure=new JSONObject(body.toString());String code=failure.optString("error","");if(status==503||"worldnews_not_configured".equals(code))error="Add the WorldNewsAPI key to the Cloudflare Worker secret WORLDNEWS_API_KEY.";else if(status==402)error="The WorldNewsAPI daily quota has been reached.";else if(status==401||status==403)error="The WorldNewsAPI key was rejected. Check the Cloudflare Worker secret.";else error="News service returned HTTP "+status+".";}
                else{JSONObject response=new JSONObject(body.toString());JSONArray articles=response.optJSONArray("articles");if(articles!=null)for(int i=0;i<articles.length();i++){JSONObject article=articles.optJSONObject(i);if(article!=null&&!article.optString("title","").isEmpty()&&!article.optString("url","").isEmpty())found.add(article);}}
            }catch(Exception e){if(error.isEmpty())error="News is temporarily unavailable. Check the Cloudflare Worker connection.";}
            finally{if(connection!=null)connection.disconnect();}
            final String finalError=error;runOnUiThread(()->{newsLoading=false;newsError=finalError;if(finalError.isEmpty()){newsArticles.clear();newsArticles.addAll(found);newsFetchedAt=System.currentTimeMillis();}renderWorldNewsContent();});
        },"mraprguild-world-news").start();
    }
    private void renderWorldNewsContent(){
        if(newsContainer==null)return;newsContainer.removeAllViews();
        LinearLayout heading=new LinearLayout(this);heading.setGravity(Gravity.CENTER_VERTICAL);TextView title=new TextView(this);title.setText("TOP STORIES");title.setTextSize(14);title.setTypeface(null,1);title.setLetterSpacing(0.06f);title.setTextColor(darkMode?Color.WHITE:0xff202124);heading.addView(title,new LinearLayout.LayoutParams(0,-2,1));TextView refresh=new TextView(this);refresh.setText(newsLoading?"LOADING…":"↻  REFRESH");refresh.setTextSize(10);refresh.setTypeface(null,1);refresh.setTextColor(ACCENTS[themeIndex]);refresh.setPadding(dp(8),dp(7),dp(2),dp(7));refresh.setOnClickListener(v->loadWorldNews(true));heading.addView(refresh);newsContainer.addView(heading);
        TextView source=new TextView(this);source.setText("India · English  ·  World News API");source.setTextSize(10);source.setTextColor(darkMode?0xffaeb5c1:0xff737985);source.setPadding(0,dp(2),0,dp(8));newsContainer.addView(source);
        if(newsLoading&&newsArticles.isEmpty()){addNewsMessage("Loading today’s top stories…",false);return;}
        if(!newsError.isEmpty()){addNewsMessage(newsError,true);return;}
        if(newsArticles.isEmpty()){addNewsMessage("No top stories are available right now.",true);return;}
        int count=Math.min(newsArticles.size(),8);
        for(int i=0;i<count;i++){
            JSONObject article=newsArticles.get(i);String headline=article.optString("title","");String summary=article.optString("summary","");String publisher=article.optString("source","News");String date=article.optString("publishedAt","");String url=article.optString("url","");
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(13),dp(11),dp(13),dp(11));card.setBackground(roundBackground(darkMode?0xc51a1d24:0xdafcfcfd,dp(15)));LinearLayout.LayoutParams cardLp=new LinearLayout.LayoutParams(-1,-2);cardLp.bottomMargin=dp(8);newsContainer.addView(card,cardLp);
            addNewsImage(card,article.optString("image",""));
            TextView meta=new TextView(this);meta.setText(publisher+(date.isEmpty()?"":"  ·  "+date.replace('T',' ').replace("Z","")));meta.setTextSize(9);meta.setTextColor(ACCENTS[themeIndex]);card.addView(meta);
            TextView headlineView=new TextView(this);headlineView.setText(headline);headlineView.setTextSize(13);headlineView.setTypeface(null,1);headlineView.setTextColor(darkMode?Color.WHITE:0xff202124);headlineView.setPadding(0,dp(4),0,dp(2));card.addView(headlineView);
            if(!summary.isEmpty()){TextView summaryView=new TextView(this);summaryView.setText(summary);summaryView.setTextSize(11);summaryView.setMaxLines(3);summaryView.setEllipsize(android.text.TextUtils.TruncateAt.END);summaryView.setTextColor(darkMode?0xffb8bec9:0xff626874);card.addView(summaryView);}
            card.setOnClickListener(v->navigate(url));
        }
        TextView attribution=new TextView(this);attribution.setText("Headlines provided by World News API · Tap a story to open its publisher");attribution.setTextSize(9);attribution.setTextColor(darkMode?0xff8f96a1:0xff848b96);attribution.setPadding(dp(3),dp(2),dp(3),dp(8));newsContainer.addView(attribution);
    }
    private void addNewsImage(LinearLayout card,String imageUrl){
        FrameLayout frame=new FrameLayout(this);LinearLayout.LayoutParams frameLp=new LinearLayout.LayoutParams(-1,dp(148));frameLp.bottomMargin=dp(9);card.addView(frame,frameLp);
        GradientDrawable placeholder=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{darkMode?0xff29232b:0xffe4e7eb,darkMode?0xff1a1d24:0xffcfd5dc});placeholder.setCornerRadius(dp(12));
        ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);image.setBackground(placeholder);image.setClipToOutline(true);frame.addView(image,new FrameLayout.LayoutParams(-1,-1));
        TextView fallback=new TextView(this);fallback.setText("MRAPRGUILD  •  TOP STORY");fallback.setTextSize(10);fallback.setTypeface(null,1);fallback.setLetterSpacing(0.08f);fallback.setTextColor(darkMode?0xffd4d9e1:0xff626874);fallback.setGravity(Gravity.CENTER);frame.addView(fallback,new FrameLayout.LayoutParams(-1,-1));
        if(imageUrl==null||imageUrl.isEmpty())return;
        image.setTag(imageUrl);Bitmap cached=newsImageCache.get(imageUrl);if(cached!=null){image.setImageBitmap(cached);fallback.setVisibility(View.GONE);return;}
        newsImageExecutor.execute(()->{
            Bitmap bitmap=downloadNewsImage(imageUrl);if(bitmap==null)return;newsImageCache.put(imageUrl,bitmap);
            runOnUiThread(()->{if(imageUrl.equals(image.getTag())){image.setImageBitmap(bitmap);fallback.setVisibility(View.GONE);}});
        });
    }
    private Bitmap downloadNewsImage(String imageUrl){
        HttpURLConnection connection=null;
        try{
            URL imageUrlObject=new URL(imageUrl);if(!"https".equalsIgnoreCase(imageUrlObject.getProtocol()))return null;
            connection=(HttpURLConnection)imageUrlObject.openConnection();connection.setConnectTimeout(7000);connection.setReadTimeout(10000);connection.setInstanceFollowRedirects(true);connection.setRequestProperty("Accept","image/avif,image/webp,image/jpeg,image/png,*/*;q=0.7");
            if(connection.getResponseCode()!=200||!"https".equalsIgnoreCase(connection.getURL().getProtocol()))return null;
            String contentType=connection.getContentType();if(contentType==null||!contentType.toLowerCase(java.util.Locale.US).startsWith("image/"))return null;
            int contentLength=connection.getContentLength();if(contentLength>6*1024*1024)return null;
            ByteArrayOutputStream output=new ByteArrayOutputStream();byte[] buffer=new byte[8192];int count,total=0;
            try(InputStream input=connection.getInputStream()){while((count=input.read(buffer))!=-1){total+=count;if(total>6*1024*1024)return null;output.write(buffer,0,count);}}
            byte[] bytes=output.toByteArray();BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);
            if(bounds.outWidth<=0||bounds.outHeight<=0)return null;
            BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=1;while(bounds.outWidth/(options.inSampleSize*2)>1280||bounds.outHeight/(options.inSampleSize*2)>900)options.inSampleSize*=2;options.inPreferredConfig=Bitmap.Config.RGB_565;
            return BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
        }catch(Exception ignored){return null;}finally{if(connection!=null)connection.disconnect();}
    }

    private void addNewsMessage(String message,boolean retry){
        TextView empty=new TextView(this);empty.setText(message);empty.setTextSize(11);empty.setTextColor(darkMode?0xffb6bdc7:0xff69707a);empty.setPadding(dp(12),dp(12),dp(12),dp(12));empty.setBackground(roundBackground(darkMode?0x661a1d24:0x66ffffff,dp(14)));newsContainer.addView(empty);
        if(retry){TextView button=new TextView(this);button.setText("Try again");button.setTextSize(11);button.setTypeface(null,1);button.setTextColor(ACCENTS[themeIndex]);button.setGravity(Gravity.RIGHT);button.setPadding(dp(8),dp(8),dp(8),dp(8));button.setOnClickListener(v->loadWorldNews(true));newsContainer.addView(button);}
    }

    private GradientDrawable glassSurface(){GradientDrawable glass=new GradientDrawable();glass.setColor(darkMode?0xc51a1d24:0xdafcfcfd);glass.setCornerRadius(dp(19));glass.setStroke(dp(1),darkMode?0x55ffffff:0x70ffffff);return glass;}
    private void populateStartShortcuts(){
        if(startShortcutGrid==null)return;startShortcutGrid.removeAllViews();ArrayList<String[]> items=new ArrayList<>();items.add(new String[]{"G","Google","https://www.google.com"});items.add(new String[]{"▶","YouTube","https://www.youtube.com"});items.add(new String[]{"f","Facebook","https://www.facebook.com"});items.add(new String[]{"◎","Instagram","https://www.instagram.com"});items.add(new String[]{"⌘","GitHub","https://github.com"});items.add(new String[]{"✉","WhatsApp","https://web.whatsapp.com"});items.add(new String[]{"⇩","Downloads","__downloads__"});items.add(new String[]{"☆","Bookmarks","__bookmarks__"});
        for(String saved:prefs.getStringSet("home_shortcuts",new LinkedHashSet<>())){String[] parts=saved.split("\\t",2);if(parts.length==2)items.add(new String[]{"↗",parts[0],parts[1],saved});}
        int columns=dp(360)<=getResources().getDisplayMetrics().widthPixels?5:4;int index=0;while(index<items.size()){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);startShortcutGrid.addView(row,new LinearLayout.LayoutParams(-1,-2));for(int column=0;column<columns&&index<items.size();column++,index++){String[] item=items.get(index);boolean custom=item.length>3;addStartShortcut(row,item[0],item[1],item[2],custom,custom?item[3]:null);}if(index>=items.size()&&(items.size()%columns)!=0){for(int c=items.size()%columns;c<columns;c++)row.addView(new View(this),new LinearLayout.LayoutParams(0,dp(76),1));}}
    }
    private void addStartShortcut(LinearLayout row,String icon,String label,String url,boolean custom,String stored){
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);tile.setPadding(dp(2),dp(5),dp(2),dp(3));LinearLayout.LayoutParams tileLp=new LinearLayout.LayoutParams(0,dp(76),1);tileLp.setMargins(dp(1),dp(1),dp(1),dp(1));row.addView(tile,tileLp);QuickAccessIcon badge=new QuickAccessIcon(label,url,custom);badge.setBackground(roundBackground(darkMode?0xc6362930:0xcffff0f1,dp(17)));tile.addView(badge,new LinearLayout.LayoutParams(dp(48),dp(48)));TextView name=new TextView(this);name.setText(label);name.setTextSize(10);name.setTextColor(darkMode?0xffeef0f4:0xff30343b);name.setGravity(Gravity.CENTER);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams nameLp=new LinearLayout.LayoutParams(-1,-2);nameLp.topMargin=dp(4);tile.addView(name,nameLp);tile.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(darkMode?0x22ffffff:0x18000000),new ColorDrawable(Color.TRANSPARENT),null));tile.setOnClickListener(v->{if("__downloads__".equals(url)){showDownloadManager();return;}if("__bookmarks__".equals(url)){showBookmarks();return;}navigate(url);});if(custom&&stored!=null)tile.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle("Remove shortcut?").setMessage("Remove "+label+" from quick access?").setNegativeButton("Keep",null).setPositiveButton("Remove",(d,w)->{Set<String> copy=new LinkedHashSet<>(prefs.getStringSet("home_shortcuts",new LinkedHashSet<>()));copy.remove(stored);prefs.edit().putStringSet("home_shortcuts",copy).apply();populateStartShortcuts();}).show();return true;});
    }
    private void loadShortcutFavicon(String target,Consumer<Bitmap> callback){
        Uri site=Uri.parse(target);String host=site.getHost();if(!"https".equalsIgnoreCase(site.getScheme())||host==null||host.isEmpty())return;
        Bitmap cached=shortcutFaviconCache.get(host);if(cached!=null){callback.accept(cached);return;}
        new Thread(()->{Bitmap icon=null;HttpURLConnection connection=null;try{
            int port=site.getPort();String iconUrl="https://"+host+(port>0?":"+port:"")+"/favicon.ico";
            connection=(HttpURLConnection)new URL(iconUrl).openConnection();connection.setConnectTimeout(3500);connection.setReadTimeout(3500);connection.setInstanceFollowRedirects(true);connection.setRequestProperty("User-Agent","MraprguildBrowser/1.3");
            if(connection.getResponseCode()==200&&connection.getContentLengthLong()<=1024*1024&&connection.getURL().getProtocol().equalsIgnoreCase("https"))try(InputStream input=connection.getInputStream()){Bitmap decoded=BitmapFactory.decodeStream(input);if(decoded!=null)icon=Bitmap.createScaledBitmap(decoded,96,96,true);}
        }catch(Exception ignored){}finally{if(connection!=null)connection.disconnect();}
            Bitmap result=icon;runOnUiThread(()->{if(result!=null)shortcutFaviconCache.put(host,result);callback.accept(result);});
        },"mraprguild-favicon").start();
    }
    private final class QuickAccessIcon extends View{
        private final String label,url;private final boolean custom;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private Bitmap siteIcon;
        QuickAccessIcon(String label,String url,boolean custom){super(MainActivity.this);this.label=label;this.url=url;this.custom=custom;setLayerType(View.LAYER_TYPE_SOFTWARE,null);if(custom)loadShortcutFavicon(url,result->{if(result!=null){siteIcon=result;invalidate();}});}
        private void setPaint(int color,Paint.Style style,float width){paint.reset();paint.setAntiAlias(true);paint.setColor(color);paint.setStyle(style);paint.setStrokeWidth(width*getResources().getDisplayMetrics().density);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStrokeJoin(Paint.Join.ROUND);}
        @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);canvas.save();canvas.translate(getWidth()/2f,getHeight()/2f);canvas.scale(dp(1),dp(1));float s=1f;String key=label.toLowerCase(java.util.Locale.ROOT);
            if(custom&&siteIcon!=null){paint.setAntiAlias(true);paint.setFilterBitmap(true);canvas.drawBitmap(siteIcon,null,new RectF(-15,-15,15,15),paint);}
            else if("google".equals(key)){drawGoogle(canvas);}
            else if("youtube".equals(key)){setPaint(0xffff0033,Paint.Style.FILL,0);canvas.drawRoundRect(-16,-11,16,11,5,5,paint);Path play=new Path();play.moveTo(-4,-7);play.lineTo(8,0);play.lineTo(-4,7);play.close();setPaint(Color.WHITE,Paint.Style.FILL,0);canvas.drawPath(play,paint);}
            else if("facebook".equals(key)){setPaint(0xff1877f2,Paint.Style.FILL,0);canvas.drawCircle(0,0,16,paint);setPaint(Color.WHITE,Paint.Style.FILL,0);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextSize(31);canvas.drawText("f",-5,11,paint);}
            else if("instagram".equals(key)){RectF box=new RectF(-15,-15,15,15);setPaint(Color.WHITE,Paint.Style.FILL,0);paint.setShader(new LinearGradient(-15,-15,15,15,0xff833ab4,0xfffcb045,Shader.TileMode.CLAMP));canvas.drawRoundRect(box,8,8,paint);paint.setShader(null);setPaint(Color.WHITE,Paint.Style.STROKE,2.5f);canvas.drawRoundRect(new RectF(-9,-9,9,9),5,5,paint);canvas.drawCircle(0,0,4,paint);setPaint(Color.WHITE,Paint.Style.FILL,0);canvas.drawCircle(6,-6,1.5f,paint);}
            else if("github".equals(key)){setPaint(0xff17191f,Paint.Style.FILL,0);canvas.drawCircle(0,0,16,paint);Path cat=new Path();cat.moveTo(-11,-7);cat.lineTo(-14,-15);cat.lineTo(-6,-12);cat.quadTo(0,-15,6,-12);cat.lineTo(14,-15);cat.lineTo(11,-6);cat.quadTo(15,1,11,7);cat.lineTo(10,14);cat.lineTo(4,12);cat.lineTo(-4,12);cat.lineTo(-10,14);cat.lineTo(-11,7);cat.quadTo(-15,0,-11,-7);cat.close();setPaint(Color.WHITE,Paint.Style.FILL,0);canvas.drawPath(cat,paint);setPaint(0xff17191f,Paint.Style.FILL,0);canvas.drawCircle(-5,-2,1.4f,paint);canvas.drawCircle(5,-2,1.4f,paint);}
            else if("whatsapp".equals(key)){setPaint(0xff25d366,Paint.Style.FILL,0);canvas.drawCircle(0,0,16,paint);Path bubble=new Path();bubble.moveTo(-10,-10);bubble.quadTo(-14,-4,-10,3);bubble.lineTo(-12,10);bubble.lineTo(-5,8);bubble.quadTo(5,13,11,5);bubble.quadTo(16,-3,10,-10);bubble.quadTo(2,-16,-6,-12);bubble.close();setPaint(Color.WHITE,Paint.Style.STROKE,2f);canvas.drawPath(bubble,paint);Path phone=new Path();phone.moveTo(-6,-7);phone.quadTo(-9,-5,-5,1);phone.quadTo(-1,7,5,7);phone.quadTo(8,6,7,3);phone.lineTo(3,1);phone.lineTo(1,3);phone.quadTo(-2,2,-3,-1);phone.lineTo(-1,-3);phone.close();setPaint(Color.WHITE,Paint.Style.STROKE,2.2f);canvas.drawPath(phone,paint);}
            else if("downloads".equals(key)){int c=ACCENTS[themeIndex];setPaint(c,Paint.Style.STROKE,3.2f);canvas.drawLine(0,-13,0,5,paint);canvas.drawLine(-7,-1,0,6,paint);canvas.drawLine(7,-1,0,6,paint);canvas.drawLine(-12,11,12,11,paint);canvas.drawLine(-12,11,-12,7,paint);canvas.drawLine(12,11,12,7,paint);}
            else if("bookmarks".equals(key)){Path ribbon=new Path();ribbon.moveTo(-9,-13);ribbon.lineTo(9,-13);ribbon.lineTo(9,13);ribbon.lineTo(0,7);ribbon.lineTo(-9,13);ribbon.close();setPaint(ACCENTS[themeIndex],Paint.Style.STROKE,2.7f);canvas.drawPath(ribbon,paint);}
            else if("add".equals(key)){setPaint(ACCENTS[themeIndex],Paint.Style.STROKE,2.7f);canvas.drawLine(-9,0,9,0,paint);canvas.drawLine(0,-9,0,9,paint);}
            else if(custom){setPaint(ACCENTS[themeIndex],Paint.Style.STROKE,2.7f);canvas.drawLine(-8,8,8,-8,paint);canvas.drawLine(1,-8,8,-8,paint);canvas.drawLine(8,-8,8,-1,paint);}
            else{setPaint(ACCENTS[themeIndex],Paint.Style.FILL,0);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextSize(20);String first=label.isEmpty()?"?":label.substring(0,1).toUpperCase(java.util.Locale.ROOT);canvas.drawText(first,-paint.measureText(first)/2f,7,paint);}
            canvas.restore();
        }
        private void drawGoogle(Canvas canvas){RectF ring=new RectF(-12,-12,12,12);setPaint(0xff4285f4,Paint.Style.STROKE,4.2f);canvas.drawArc(ring,-43,88,false,paint);setPaint(0xff34a853,Paint.Style.STROKE,4.2f);canvas.drawArc(ring,45,86,false,paint);setPaint(0xfffbbc05,Paint.Style.STROKE,4.2f);canvas.drawArc(ring,131,88,false,paint);setPaint(0xffea4335,Paint.Style.STROKE,4.2f);canvas.drawArc(ring,219,98,false,paint);setPaint(0xff4285f4,Paint.Style.STROKE,4.2f);canvas.drawLine(0,0,12,0,paint);}
    }
    private void showAddHomeShortcut(){
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(20),dp(5),dp(20),dp(2));EditText label=new EditText(this);label.setSingleLine(true);label.setHint("Shortcut name");form.addView(label);EditText url=new EditText(this);url.setSingleLine(true);url.setHint("https://example.com");url.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);form.addView(url);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Add quick access shortcut").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String name=label.getText().toString().trim(),address=url.getText().toString().trim();if(!address.matches("(?i)^[a-z][a-z0-9+.-]*://.*"))address="https://"+address;if(name.isEmpty()){label.setError("Enter a name");return;}if(!isHttps(address)){url.setError("Enter a valid HTTPS website");return;}Set<String> shortcuts=new LinkedHashSet<>(prefs.getStringSet("home_shortcuts",new LinkedHashSet<>()));shortcuts.add(name.replace("\\t"," ")+"\\t"+address);prefs.edit().putStringSet("home_shortcuts",shortcuts).apply();populateStartShortcuts();dialog.dismiss();}));dialog.show();
    }
    private void setStartPageVisible(boolean visible,boolean animate){
        if(startPageView==null)return;int target=visible?View.VISIBLE:View.GONE;if(startPageView.getVisibility()==target)return;if(visible){startPageView.setVisibility(View.VISIBLE);startPageView.bringToFront();startPageView.scrollTo(0,0);if(animate){startPageRoot.setAlpha(0f);startPageRoot.setTranslationY(dp(15));startPageRoot.animate().alpha(1f).translationY(0).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();for(int i=0;i<startPageRoot.getChildCount();i++){View child=startPageRoot.getChildAt(i);child.setAlpha(0f);child.setTranslationY(dp(8));child.animate().alpha(1f).translationY(0).setStartDelay(Math.min(i*35,210)).setDuration(230).setInterpolator(new DecelerateInterpolator()).start();}}}else{startPageView.setVisibility(View.GONE);}
    }
    private void goHome(){String home=homePage();String target=home.isEmpty()?"about:blank":home;if(session==null)openBrowserSession(target);else session.loadUri(target);}
    private void navigateBack(){if(session!=null)try{session.goBack();}catch(Exception ignored){}}
    private void navigateForward(){if(session!=null)try{session.goForward();}catch(Exception ignored){}}
    private void reloadCurrentPage(){if(session==null){openBrowserSession(null);return;}try{session.reload();}catch(Exception ignored){}} 
    private void updateNavigationControls(){if(backAction!=null)backAction.setAlpha(canBack?1f:0.48f);if(forwardAction!=null)forwardAction.setAlpha(canForward?1f:0.48f);if(reloadAction!=null)reloadAction.setAlpha(1f);}

    private void bindGeckoMediaSession(GeckoSession targetSession,BrowserTab owner){
        targetSession.setMediaSessionDelegate(new MediaSession.Delegate(){
            @Override public void onActivated(GeckoSession source,MediaSession media){if(owner==activeBrowserTab)activeWebMediaSession=media;}
            @Override public void onDeactivated(GeckoSession source,MediaSession media){if(activeWebMediaSession==media){activeWebMediaSession=null;webMediaPlaying=false;stopMediaNotification();}}
            @Override public void onMetadata(GeckoSession source,MediaSession media,MediaSession.Metadata metadata){if(owner==activeBrowserTab){browserPageTitle=owner.title==null||owner.title.isEmpty()?"Web media":owner.title;if(webMediaPlaying)publishMediaNotification(true);}}
            @Override public void onPlay(GeckoSession source,MediaSession media){if(owner==activeBrowserTab){activeWebMediaSession=media;webMediaPlaying=true;publishMediaNotification(true);}}
            @Override public void onPause(GeckoSession source,MediaSession media){if(owner==activeBrowserTab){webMediaPlaying=false;publishMediaNotification(false);}}
            @Override public void onStop(GeckoSession source,MediaSession media){if(owner==activeBrowserTab){webMediaPlaying=false;stopMediaNotification();}}
            @Override public void onFullscreen(GeckoSession source,MediaSession media,boolean enabled,MediaSession.ElementMetadata metadata){runOnUiThread(()->{if(owner==activeBrowserTab){if(enabled)enterVideoFullscreen();else exitVideoFullscreen(false);}});}
        });
    }
    private void ensureSystemMediaSession(){
        if(systemMediaSession!=null)return;
        systemMediaSession=new android.media.session.MediaSession(this,"Mraprguild Browser");
        systemMediaSession.setFlags(android.media.session.MediaSession.FLAG_HANDLES_MEDIA_BUTTONS|android.media.session.MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
        systemMediaSession.setCallback(new android.media.session.MediaSession.Callback(){
            @Override public void onPlay(){MediaSession media=activeWebMediaSession;if(media!=null)media.play();}
            @Override public void onPause(){MediaSession media=activeWebMediaSession;if(media!=null)media.pause();}
            @Override public void onStop(){MediaSession media=activeWebMediaSession;if(media!=null)media.stop();}
            @Override public void onSkipToNext(){MediaSession media=activeWebMediaSession;if(media!=null)media.nextTrack();}
            @Override public void onSkipToPrevious(){MediaSession media=activeWebMediaSession;if(media!=null)media.previousTrack();}
            @Override public void onSeekTo(long position){MediaSession media=activeWebMediaSession;if(media!=null)media.seekTo(position/1000.0,false);}
        });
    }
    private void publishMediaNotification(boolean playing){
        if(!prefs.getBoolean("background_audio",true))return;
        ensureSystemMediaSession();String title=browserPageTitle==null||browserPageTitle.isEmpty()?"Web media":browserPageTitle;
        systemMediaSession.setMetadata(new android.media.MediaMetadata.Builder().putString(android.media.MediaMetadata.METADATA_KEY_TITLE,title).putString(android.media.MediaMetadata.METADATA_KEY_ARTIST,"Mraprguild Browser").build());
        long actions=android.media.session.PlaybackState.ACTION_PLAY|android.media.session.PlaybackState.ACTION_PAUSE|android.media.session.PlaybackState.ACTION_PLAY_PAUSE|android.media.session.PlaybackState.ACTION_STOP|android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT|android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS|android.media.session.PlaybackState.ACTION_SEEK_TO;
        int state=playing?android.media.session.PlaybackState.STATE_PLAYING:android.media.session.PlaybackState.STATE_PAUSED;
        systemMediaSession.setPlaybackState(new android.media.session.PlaybackState.Builder().setActions(actions).setState(state,android.media.session.PlaybackState.PLAYBACK_POSITION_UNKNOWN,1f).build());systemMediaSession.setActive(true);
        Intent service=new Intent(this,BrowserMediaService.class).setAction(BrowserMediaService.ACTION_UPDATE);service.putExtra(BrowserMediaService.EXTRA_SESSION_TOKEN,systemMediaSession.getSessionToken());service.putExtra(BrowserMediaService.EXTRA_TITLE,title);service.putExtra(BrowserMediaService.EXTRA_PLAYING,playing);
        try{if(Build.VERSION.SDK_INT>=26)startForegroundService(service);else startService(service);}catch(Exception e){Toast.makeText(this,"Background playback notification could not start",Toast.LENGTH_SHORT).show();}
    }
    private void stopMediaNotification(){
        try{stopService(new Intent(this,BrowserMediaService.class));}catch(Exception ignored){}
        if(systemMediaSession!=null){systemMediaSession.setActive(false);systemMediaSession.setPlaybackState(new android.media.session.PlaybackState.Builder().setState(android.media.session.PlaybackState.STATE_STOPPED,0,0f).build());}
    }
    static void dispatchMediaControl(String action){
        new Handler(Looper.getMainLooper()).post(()->{MediaSession media=activeWebMediaSession;if(media==null)return;if(BrowserMediaService.ACTION_PLAY.equals(action))media.play();else if(BrowserMediaService.ACTION_PAUSE.equals(action))media.pause();else if(BrowserMediaService.ACTION_STOP.equals(action))media.stop();});
    }

    private void openBrowserSession(String uri) {
        canBack=false;canForward=false;updateNavigationControls();
        if(activeBrowserTab==null){activeBrowserTab=new BrowserTab(nextTabId++,privateMode);browserTabs.add(activeBrowserTab);}
        BrowserTab owner=activeBrowserTab;owner.privateMode=privateMode;
        if(session!=null){
            stopMediaNotification();activeWebMediaSession=null;
            try{session.setFocused(false);session.setActive(false);}catch(Exception ignored){}
            try{if(geckoView!=null)geckoView.releaseSession();}catch(Exception ignored){}
            try{session.close();}catch(Exception ignored){}
        }
        String target=uri;
        if(target==null&&!privateMode&&getLastNonConfigurationInstance() instanceof String)target=(String)getLastNonConfigurationInstance();
        if(target==null||target.trim().isEmpty())target=homePage().isEmpty()?"about:blank":homePage();
        owner.url=target;owner.title="New tab";owner.canGoBack=false;owner.canGoForward=false;
        session=createBrowserSession(owner);owner.session=session;
        session.setActive(true);session.setFocused(true);geckoView.setSession(session);
        address.setText("about:blank".equalsIgnoreCase(target)&&homePage().isEmpty()?"":target);
        privateBadge.setVisibility(privateMode?View.VISIBLE:View.GONE);
        setStartPageVisible("about:blank".equalsIgnoreCase(target)&&homePage().isEmpty(),false);
        session.loadUri(target);updateNavigationControls();updateTabsAction();
    }

    private GeckoSession createBrowserSession(BrowserTab owner) {
        GeckoSessionSettings settings=new GeckoSessionSettings.Builder()
            .usePrivateMode(owner.privateMode)
            .useTrackingProtection(prefs.getBoolean("adblock",true))
            .userAgentMode(prefs.getBoolean("desktop_mode",false)?GeckoSessionSettings.USER_AGENT_MODE_DESKTOP:GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
            .viewportMode(prefs.getBoolean("desktop_mode",false)?GeckoSessionSettings.VIEWPORT_MODE_DESKTOP:GeckoSessionSettings.VIEWPORT_MODE_MOBILE)
            .allowJavascript(prefs.getBoolean("javascript",true))
            .suspendMediaWhenInactive(!prefs.getBoolean("background_audio",true)).build();
        GeckoSession targetSession=new GeckoSession(settings);
        bindGeckoMediaSession(targetSession,owner);
        targetSession.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override public void onLocationChange(GeckoSession s,String url,List<GeckoSession.PermissionDelegate.ContentPermission> perms,Boolean gesture) {
                runOnUiThread(()->{
                    if(url!=null)owner.url=url;
                    if(owner!=activeBrowserTab)return;
                    boolean home=url!=null&&"about:blank".equalsIgnoreCase(url)&&homePage().isEmpty();
                    address.setText(home?"":(url==null?"":url));setStartPageVisible(home,true);
                });
            }
            @Override public void onCanGoBack(GeckoSession s,boolean value){runOnUiThread(()->{owner.canGoBack=value;if(owner==activeBrowserTab){canBack=value;updateNavigationControls();}});}
            @Override public void onCanGoForward(GeckoSession s,boolean value){runOnUiThread(()->{owner.canGoForward=value;if(owner==activeBrowserTab){canForward=value;updateNavigationControls();}});}
            @Override public GeckoResult<GeckoSession> onNewSession(GeckoSession source,String uri) {
                if(browserTabs.size()>=20){runOnUiThread(()->Toast.makeText(MainActivity.this,"Close a tab before opening another (20-tab limit)",Toast.LENGTH_SHORT).show());return GeckoResult.fromValue(null);}
                BrowserTab tab=new BrowserTab(nextTabId++,owner.privateMode);tab.url=uri;tab.title="New tab";browserTabs.add(tab);tab.session=createBrowserSession(tab);switchBrowserTab(tab);updateTabsAction();return GeckoResult.fromValue(tab.session);
            }
            @Override public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession s,GeckoSession.NavigationDelegate.LoadRequest request) {
                Uri link=Uri.parse(request.uri);String scheme=link.getScheme()==null?"":link.getScheme().toLowerCase();
                if("about".equals(scheme)&&"blank".equalsIgnoreCase(link.getSchemeSpecificPart()))return GeckoResult.fromValue(AllowOrDeny.ALLOW);
                if(scheme.equals("http")||scheme.equals("https"))return checkSafeBrowsing(request.uri);
                try{startActivity(new Intent(Intent.ACTION_VIEW,link));}catch(Exception ignored){}
                return GeckoResult.fromValue(AllowOrDeny.DENY);
            }
        });
        targetSession.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override public void onProgressChange(GeckoSession s,int value){runOnUiThread(()->{if(owner==activeBrowserTab){progress.setProgress(value);progress.setVisibility(value>=100?View.GONE:View.VISIBLE);}});}
            @Override public void onPageStart(GeckoSession s,String url){runOnUiThread(()->{if(owner==activeBrowserTab&&!"about:blank".equalsIgnoreCase(url))progress.setVisibility(View.VISIBLE);});}
            @Override public void onPageStop(GeckoSession s,boolean success){runOnUiThread(()->{if(owner==activeBrowserTab)progress.setVisibility(View.GONE);});}
        });
        targetSession.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override public void onTitleChange(GeckoSession s,String title){if(title!=null&&!title.isEmpty())runOnUiThread(()->{owner.title=title;if(owner==activeBrowserTab){setTitle(title+" · Mraprguild Browser");browserPageTitle=title;updateTabsAction();}});}
            @Override public void onFullScreen(GeckoSession s,boolean fullScreen){runOnUiThread(()->{if(owner!=activeBrowserTab)return;if(fullScreen)enterVideoFullscreen();else exitVideoFullscreen(false);});}
            @Override public void onExternalResponse(GeckoSession s,org.mozilla.geckoview.WebResponse response) {
                String mime=response.headers==null?null:response.headers.get("content-type");
                runOnUiThread(()->download(response.uri,mime));
            }
        });
        targetSession.setPermissionDelegate(permissionDelegate());
        targetSession.open(runtime);
        return targetSession;
    }

    private void addBrowserTab(){
        if(browserTabs.size()>=20){Toast.makeText(this,"Close a tab before opening another (20-tab limit)",Toast.LENGTH_SHORT).show();return;}
        BrowserTab tab=new BrowserTab(nextTabId++,privateMode);tab.url=homePage().isEmpty()?"about:blank":homePage();tab.title="New tab";browserTabs.add(tab);switchBrowserTab(tab);
    }
    private void switchBrowserTab(BrowserTab tab){
        if(tab==null||!browserTabs.contains(tab))return;
        if(tab==activeBrowserTab&&session==tab.session){updateTabsAction();return;}
        if(session!=null){
            try{session.setFocused(false);session.setActive(false);}catch(Exception ignored){}
            try{if(geckoView!=null)geckoView.releaseSession();}catch(Exception ignored){}
        }
        activeBrowserTab=tab;privateMode=tab.privateMode;prefs.edit().putBoolean("private_mode",privateMode).apply();
        boolean needsLoad=tab.session==null||!tab.session.isOpen();
        if(needsLoad)tab.session=createBrowserSession(tab);
        session=tab.session;session.setActive(true);session.setFocused(true);geckoView.setSession(session);
        canBack=tab.canGoBack;canForward=tab.canGoForward;
        String url=tab.url==null||tab.url.isEmpty()?(homePage().isEmpty()?"about:blank":homePage()):tab.url;
        if(needsLoad)session.loadUri(url);
        address.setText("about:blank".equalsIgnoreCase(url)&&homePage().isEmpty()?"":url);
        privateBadge.setVisibility(privateMode?View.VISIBLE:View.GONE);
        setStartPageVisible("about:blank".equalsIgnoreCase(url)&&homePage().isEmpty(),false);
        if(tab.title!=null&&!tab.title.isEmpty())setTitle(tab.title+" · Mraprguild Browser");
        updateNavigationControls();updateTabsAction();
    }
    private void updateTabsAction(){
        if(tabsAction!=null){tabsAction.setText("▢ "+browserTabs.size());tabsAction.setContentDescription(browserTabs.size()+" open tabs");}
    }

    private void showTabs(){showTabsDialog();}
    private void showTabsDialog(){
        if(tabsDialog!=null&&tabsDialog.isShowing())return;
        Dialog dialog=new Dialog(this);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(18),dp(10),dp(18),dp(12));int surface=darkMode?0xff171a20:0xfff2f4f8;page.setBackgroundColor(surface);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=new TextView(this);title.setText("Open tabs");title.setTextSize(23);title.setTypeface(null,1);title.setTextColor(darkMode?Color.WHITE:0xff202124);header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        Button newTab=smallButton("＋");newTab.setContentDescription("Open new tab");header.addView(newTab,new LinearLayout.LayoutParams(dp(44),dp(44)));
        Button close=smallButton("×");close.setContentDescription("Close tab list");header.addView(close,new LinearLayout.LayoutParams(dp(44),dp(44)));page.addView(header);
        TextView summary=new TextView(this);summary.setTextSize(12);summary.setTextColor(darkMode?0xffaeb5c1:0xff66707b);summary.setPadding(dp(3),dp(4),dp(3),dp(10));page.addView(summary);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);scroll.addView(list);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout footer=new LinearLayout(this);footer.setGravity(Gravity.CENTER_VERTICAL);
        Button closeAll=smallButton("Close all");closeAll.setTextSize(12);closeAll.setContentDescription("Close all tabs");footer.addView(closeAll,new LinearLayout.LayoutParams(0,dp(46),1));
        Button done=smallButton("Done");done.setTextSize(12);footer.addView(done,new LinearLayout.LayoutParams(0,dp(46),1));page.addView(footer);
        dialog.setContentView(page);dialog.setCancelable(true);tabsDialog=dialog;
        newTab.setOnClickListener(v->{dialog.dismiss();addBrowserTab();});close.setOnClickListener(v->dialog.dismiss());done.setOnClickListener(v->dialog.dismiss());
        closeAll.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Close all tabs?").setMessage("This closes all "+browserTabs.size()+" tabs and opens one fresh tab.").setNegativeButton("Cancel",null).setPositiveButton("Close all",(d,w)->{closeAllBrowserTabs();addBrowserTab();renderTabsDialog(dialog,list,summary);}).show());
        dialog.setOnDismissListener(d->{if(tabsDialog==dialog)tabsDialog=null;});
        renderTabsDialog(dialog,list,summary);
        Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawable(new ColorDrawable(surface));window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);window.setStatusBarColor(surface);window.setNavigationBarColor(surface);window.getDecorView().setSystemUiVisibility(darkMode?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);window.setLayout(-1,-1);}
        dialog.show();if(window!=null)window.setLayout(-1,-1);
    }
    private void renderTabsDialog(Dialog dialog,LinearLayout list,TextView summary){
        if(list==null||summary==null)return;list.removeAllViews();int privateCount=0;for(BrowserTab tab:browserTabs)if(tab.privateMode)privateCount++;
        summary.setText(browserTabs.size()+" open "+(browserTabs.size()==1?"tab":"tabs")+"  ·  "+privateCount+" private");
        for(BrowserTab tab:new ArrayList<>(browserTabs)){
            boolean active=tab==activeBrowserTab;
            LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(12),dp(11),dp(8),dp(11));
            card.setBackground(roundBackground(darkMode?(active?0xff30232a:0xff22252d):(active?0xffffecee:Color.WHITE),dp(17)));
            LinearLayout.LayoutParams cardLp=new LinearLayout.LayoutParams(-1,-2);cardLp.bottomMargin=dp(9);list.addView(card,cardLp);
            String host="";try{Uri parsed=Uri.parse(tab.url);host=parsed.getHost()==null?"":parsed.getHost();}catch(Exception ignored){}
            String letter=tab.privateMode?"◉":(host.isEmpty()?"M":host.substring(0,1).toUpperCase(java.util.Locale.ROOT));
            TextView favicon=new TextView(this);favicon.setText(letter);favicon.setGravity(Gravity.CENTER);favicon.setTextSize(17);favicon.setTypeface(null,1);favicon.setTextColor(ACCENTS[themeIndex]);favicon.setBackground(roundBackground(darkMode?0xff3a252b:0xffffe3e5,dp(14)));card.addView(favicon,new LinearLayout.LayoutParams(dp(44),dp(44)));
            LinearLayout details=new LinearLayout(this);details.setOrientation(LinearLayout.VERTICAL);details.setPadding(dp(11),0,dp(8),0);
            TextView name=new TextView(this);name.setText((tab.title==null||tab.title.isEmpty()?"New tab":tab.title)+(active?"  ·  ACTIVE":""));name.setTextSize(13);name.setTypeface(null,1);name.setTextColor(darkMode?Color.WHITE:0xff202124);name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);details.addView(name);
            TextView url=new TextView(this);url.setText(tab.url==null||"about:blank".equals(tab.url)?"Mraprguild Start Page":tab.url);url.setTextSize(10);url.setTextColor(darkMode?0xffaeb5c1:0xff69717d);url.setMaxLines(1);url.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);LinearLayout.LayoutParams urlLp=new LinearLayout.LayoutParams(-1,-2);urlLp.topMargin=dp(3);details.addView(url,urlLp);
            TextView mode=new TextView(this);mode.setText((tab.privateMode?"PRIVATE":"STANDARD")+(tab.canGoBack?"  ·  BACK HISTORY":"")+(tab.canGoForward?"  ·  FORWARD HISTORY":""));mode.setTextSize(9);mode.setTypeface(null,1);mode.setTextColor(ACCENTS[themeIndex]);LinearLayout.LayoutParams modeLp=new LinearLayout.LayoutParams(-1,-2);modeLp.topMargin=dp(4);details.addView(mode,modeLp);card.addView(details,new LinearLayout.LayoutParams(0,-2,1));
            Button closeTab=smallButton("×");closeTab.setTextSize(21);closeTab.setContentDescription("Close tab "+(tab.title==null?"New tab":tab.title));card.addView(closeTab,new LinearLayout.LayoutParams(dp(38),dp(42)));
            card.setOnClickListener(v->{dialog.dismiss();switchBrowserTab(tab);});closeTab.setOnClickListener(v->{closeBrowserTab(tab);renderTabsDialog(dialog,list,summary);});
        }
    }
    private void closeBrowserTab(BrowserTab tab){
        if(tab==null||!browserTabs.contains(tab))return;int index=browserTabs.indexOf(tab);boolean wasActive=tab==activeBrowserTab;
        if(wasActive){
            stopMediaNotification();activeWebMediaSession=null;
            try{if(tab.session!=null){tab.session.setFocused(false);tab.session.setActive(false);}}catch(Exception ignored){}
            try{if(geckoView!=null)geckoView.releaseSession();}catch(Exception ignored){}
            session=null;activeBrowserTab=null;
        }
        if(tab.session!=null)try{tab.session.close();}catch(Exception ignored){}
        browserTabs.remove(tab);
        if(browserTabs.isEmpty()){privateMode=false;addBrowserTab();}
        else if(wasActive)switchBrowserTab(browserTabs.get(Math.min(index,browserTabs.size()-1)));
        updateTabsAction();
    }
    private void closeAllBrowserTabs(){
        try{if(session!=null&&geckoView!=null)geckoView.releaseSession();}catch(Exception ignored){}
        stopMediaNotification();activeWebMediaSession=null;
        for(BrowserTab tab:new ArrayList<>(browserTabs)){try{if(tab.session!=null){tab.session.setFocused(false);tab.session.setActive(false);tab.session.close();}}catch(Exception ignored){}}
        browserTabs.clear();session=null;activeBrowserTab=null;canBack=false;canForward=false;updateNavigationControls();updateTabsAction();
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
        if(requestCode==REQUEST_INITIAL_SETUP){if(browserPermissionsGranted())showPermissionsReadyDialog();else showPermissionsPartialDialog();return;}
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
        else try {
            String query=URLEncoder.encode(value,StandardCharsets.UTF_8.name());
            if("Gemini Web".equals(prefs.getString("search_engine","Google"))){target="https://gemini.google.com/app?q="+query;session.loadUri(target);return;}
            target=searchUrl()+query;
        } catch(Exception e){target=homePage();}
        if(session!=null)session.loadUri(target);
    }
    private GeckoResult<AllowOrDeny> checkSafeBrowsing(String target){
        GeckoResult<AllowOrDeny> decision=new GeckoResult<>();
        if(!prefs.getBoolean("safe_browsing_enabled",false))return GeckoResult.fromValue(AllowOrDeny.ALLOW);
        String endpoint=prefs.getString("safe_browsing_backend_url","").trim();
        if(!isHttps(endpoint)){runOnUiThread(()->new AlertDialog.Builder(this).setTitle("Safe Browsing needs setup").setMessage("Add your HTTPS Safe Browsing backend in Settings before enabling URL checks.").setNegativeButton("Cancel",(d,w)->decision.complete(AllowOrDeny.DENY)).setPositiveButton("Configure",(d,w)->{decision.complete(AllowOrDeny.DENY);showSafeBrowsingSettings();}).show());return decision;}
        Thread check=new Thread(()->{
            boolean safe=false,available=false;String threats="";
            HttpURLConnection connection=null;
            try{
                connection=(HttpURLConnection)new URL(endpoint).openConnection();connection.setRequestMethod("POST");connection.setConnectTimeout(6000);connection.setReadTimeout(7000);connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json; charset=utf-8");connection.setRequestProperty("Accept","application/json");
                JSONObject payload=new JSONObject();payload.put("url",target);byte[] bytes=payload.toString().getBytes(StandardCharsets.UTF_8);connection.setFixedLengthStreamingMode(bytes.length);try(OutputStream output=connection.getOutputStream()){output.write(bytes);}
                int status=connection.getResponseCode();if(status<200||status>=300)throw new IllegalStateException("Backend returned HTTP "+status);
                StringBuilder response=new StringBuilder();try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream(),StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null){response.append(line);if(response.length()>32000)throw new IllegalStateException("Backend response too large");}}
                JSONObject verdict=new JSONObject(response.toString());if(!verdict.has("safe"))throw new IllegalStateException("Missing safety verdict");safe=verdict.optBoolean("safe",false);available=true;org.json.JSONArray types=verdict.optJSONArray("threatTypes");if(types!=null){List<String> names=new ArrayList<>();for(int i=0;i<types.length();i++)names.add(types.optString(i));threats=android.text.TextUtils.join(", ",names);}
            }catch(Exception ignored){}finally{if(connection!=null)connection.disconnect();}
            final boolean isSafe=safe,reachable=available;final String category=threats;
            runOnUiThread(()->{
                if(isSafe){decision.complete(AllowOrDeny.ALLOW);return;}
                String host=Uri.parse(target).getHost();if(host==null)host=target;
                String title=reachable?"Potentially unsafe website":"Safe Browsing check unavailable";
                String message=reachable?"Google Safe Browsing suspects "+host+" may be unsafe"+(category.isEmpty()?".":" ("+category+").")+"\n\nAdvisory provided by Google\nhttps://developers.google.com/safe-browsing":"The configured backend could not verify "+host+". Check your connection or block this navigation.";
                if(reachable&&category.contains("SOCIAL_ENGINEERING"))message+="\n\nLearn about social engineering\nhttps://developers.google.com/search/docs/monitor-debug/security/social-engineering";
                else if(reachable&&(category.contains("MALWARE")||category.contains("UNWANTED_SOFTWARE")))message+="\n\nLearn about malware and unwanted software\nhttps://developers.google.com/search/docs/monitor-debug/security/malware";
                TextView warning=new TextView(this);warning.setText(message);Linkify.addLinks(warning,Linkify.WEB_URLS);warning.setTextSize(16);warning.setTextColor(darkMode?Color.WHITE:0xff202124);warning.setMovementMethod(LinkMovementMethod.getInstance());warning.setPadding(dp(24),dp(8),dp(24),dp(8));
                new AlertDialog.Builder(this).setTitle(title).setView(warning).setNegativeButton(reachable?"Go back":"Block",(d,w)->decision.complete(AllowOrDeny.DENY)).setPositiveButton("Continue anyway",(d,w)->decision.complete(AllowOrDeny.ALLOW)).setOnCancelListener(d->decision.complete(AllowOrDeny.DENY)).show();
            });
        },"safe-browsing-check");check.start();return decision;
    }
    private void showSafeBrowsingSettings(){
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),dp(8),dp(20),dp(4));
        TextView note=new TextView(this);note.setText("Enter your HTTPS backend endpoint. The backend keeps the Google API key off the APK; the URL you visit is sent to your backend and Google Safe Browsing for lookup. Google's Safe Browsing API is for non-commercial use.");note.setTextSize(13);note.setTextColor(darkMode?0xffc4c8d0:0xff555b65);note.setPadding(0,0,0,dp(10));body.addView(note);
        EditText endpoint=new EditText(this);endpoint.setSingleLine(true);endpoint.setHint("https://your-worker.workers.dev/check");endpoint.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);endpoint.setText(prefs.getString("safe_browsing_backend_url",""));body.addView(endpoint);
        Switch enabled=new Switch(this);enabled.setText("Enable Safe Browsing URL checks");enabled.setChecked(prefs.getBoolean("safe_browsing_enabled",false));enabled.setPadding(0,dp(12),0,dp(6));body.addView(enabled);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Google Safe Browsing").setView(body).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{String value=endpoint.getText().toString().trim();if(!value.isEmpty()&&!isHttps(value)){endpoint.setError("Enter an HTTPS backend URL");return;}if(enabled.isChecked()&&value.isEmpty()){endpoint.setError("Backend URL is required when checks are enabled");return;}prefs.edit().putString("safe_browsing_backend_url",value).putBoolean("safe_browsing_enabled",enabled.isChecked()).apply();dialog.dismiss();refreshSettingsIfVisible();Toast.makeText(this,enabled.isChecked()?"Safe Browsing enabled":"Safe Browsing settings saved",Toast.LENGTH_SHORT).show();}));dialog.show();
    }
    private String searchUrl(){switch(prefs.getString("search_engine","Google")){case "DuckDuckGo":return "https://duckduckgo.com/?q=";case "Bing":return "https://www.bing.com/search?q=";case "Brave Search":return "https://search.brave.com/search?q=";case "Gemini Web":return "https://gemini.google.com/app?q=";default:return "https://www.google.com/search?q=";}}
    private String homePage(){return prefs.getString("home_page",DEFAULT_HOME);}
    private boolean isHttps(String value){Uri u=Uri.parse(value);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null;}

    private void showMenu() {
        int surface=darkMode?0xff17191f:0xfff7f8fa;
        int card=darkMode?0xff22252d:Color.WHITE;
        int primary=darkMode?0xfff5f6f8:0xff202124;
        int secondary=darkMode?0xffaeb5c1:0xff666d78;
        Dialog menu=new Dialog(this);menu.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout sheet=new LinearLayout(this);sheet.setOrientation(LinearLayout.VERTICAL);sheet.setPadding(dp(18),dp(8),dp(18),dp(12));
        GradientDrawable sheetBg=new GradientDrawable();sheetBg.setColor(surface);sheetBg.setCornerRadii(new float[]{dp(28),dp(28),dp(28),dp(28),0,0,0,0});sheet.setBackground(sheetBg);
        View handle=new View(this);handle.setBackground(roundBackground(darkMode?0xff565b66:0xffc7cbd3,dp(4)));LinearLayout.LayoutParams handleLp=new LinearLayout.LayoutParams(dp(38),dp(4));handleLp.gravity=Gravity.CENTER;handleLp.topMargin=dp(4);handleLp.bottomMargin=dp(12);sheet.addView(handle,handleLp);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(4),dp(3),dp(2),dp(14));
        LinearLayout brandMark=new LinearLayout(this);brandMark.setGravity(Gravity.CENTER);brandMark.setBackground(roundBackground(darkMode?0xff402329:0xffffe6e7,dp(17)));TextView mark=new TextView(this);mark.setText("M");mark.setTextSize(18);mark.setTypeface(null,1);mark.setTextColor(ACCENTS[themeIndex]);brandMark.addView(mark);header.addView(brandMark,new LinearLayout.LayoutParams(dp(42),dp(42)));
        LinearLayout heading=new LinearLayout(this);heading.setOrientation(LinearLayout.VERTICAL);heading.setPadding(dp(12),0,0,0);TextView title=new TextView(this);title.setText("Browser tools");title.setTextSize(20);title.setTypeface(null,1);title.setTextColor(primary);heading.addView(title);TextView subtitle=new TextView(this);subtitle.setText("Quick access to your browser");subtitle.setTextSize(12);subtitle.setTextColor(secondary);heading.addView(subtitle);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        Button close=smallButton("×");close.setTextSize(26);close.setContentDescription("Close browser tools");close.setOnClickListener(v->menu.dismiss());header.addView(close,new LinearLayout.LayoutParams(dp(42),dp(42)));sheet.addView(header);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content);sheet.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        addMenuSectionLabel(content,"TABS",secondary);
        addMenuRow(content,menu,card,primary,secondary,"▢","Open tabs",browserTabs.size()+" open · switch or close pages",this::showTabs);
        addMenuRow(content,menu,card,primary,secondary,"＋","New tab","Open another native browser tab",this::addBrowserTab);
        addMenuSectionLabel(content,"QUICK ACCESS",secondary);
        addMenuRow(content,menu,card,primary,secondary,"⚙","Settings","Search, privacy and browser preferences",this::showSettings);
        addMenuRow(content,menu,card,primary,secondary,"⇩","Downloads","Recent files and download progress",this::showDownloadManager);
        addMenuRow(content,menu,card,primary,secondary,"◐","Themes and backgrounds","30 styles and custom artwork",this::chooseTheme);
        addMenuSectionLabel(content,"PAGES & BOOKMARKS",secondary);
        addMenuRow(content,menu,card,primary,secondary,"☆","Bookmarks","Open saved pages",this::showBookmarks);
        addMenuRow(content,menu,card,primary,secondary,"＋","Add bookmark","Save the current page",this::saveBookmark);
        addMenuRow(content,menu,card,primary,secondary,"↗","Share page","Send the current page to another app",this::sharePage);
        addMenuRow(content,menu,card,primary,secondary,"↻","Reload page","Refresh the current website",this::reloadCurrentPage);
        addMenuRow(content,menu,card,primary,secondary,"⇧","Check for updates","Check GitHub for the latest public APK",()->checkForUpdate(true));
        addMenuSectionLabel(content,"PRIVACY & APP",secondary);
        addMenuRow(content,menu,card,primary,secondary,"◉",privateMode?"Private browsing: On":"Private browsing","Open a reduced-persistence session",this::togglePrivateMode);
        addMenuRow(content,menu,card,primary,secondary,"●","Site permissions","Review camera, microphone and location access",this::permissionStatus);
        addMenuRow(content,menu,card,primary,secondary,"⌫","Clear browsing data","Remove saved site data and session history",this::confirmClearData);
        addMenuRow(content,menu,card,primary,secondary,"ⓘ","About Mraprguild Browser","App version and browser engine",this::showAbout);
        TextView footer=new TextView(this);footer.setText("MRAPRGUILD BROWSER  ·  VERSION "+APP_VERSION.toUpperCase(java.util.Locale.ROOT));footer.setTextSize(10);footer.setLetterSpacing(0.08f);footer.setTextColor(secondary);footer.setGravity(Gravity.CENTER);footer.setPadding(0,dp(14),0,dp(3));content.addView(footer);
        menu.setContentView(sheet);menu.setCancelable(true);
        Window window=menu.getWindow();if(window!=null){window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);android.view.WindowManager.LayoutParams attrs=window.getAttributes();attrs.width=-1;attrs.height=(int)(getResources().getDisplayMetrics().heightPixels*0.88f);attrs.gravity=Gravity.BOTTOM;attrs.dimAmount=0.56f;window.setAttributes(attrs);window.setStatusBarColor(surface);window.setNavigationBarColor(surface);window.getDecorView().setSystemUiVisibility(darkMode?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
        menu.show();if(window!=null)window.setLayout(-1,(int)(getResources().getDisplayMetrics().heightPixels*0.88f));sheet.setAlpha(0f);sheet.setTranslationY(dp(24));sheet.animate().alpha(1f).translationY(0).setDuration(230).setInterpolator(new DecelerateInterpolator()).start();
        for(int i=0;i<content.getChildCount();i++){View child=content.getChildAt(i);child.setAlpha(0f);child.setTranslationY(dp(8));child.animate().alpha(1f).translationY(0).setStartDelay(Math.min(i*18,260)).setDuration(210).setInterpolator(new DecelerateInterpolator()).start();}
    }

    private void addMenuSectionLabel(LinearLayout parent,String label,int color){TextView heading=new TextView(this);heading.setText(label);heading.setTextSize(10);heading.setTypeface(null,1);heading.setLetterSpacing(0.12f);heading.setTextColor(color);heading.setPadding(dp(5),dp(14),dp(5),dp(7));parent.addView(heading);}
    private void addMenuRow(LinearLayout parent,Dialog menu,int card,int primary,int secondary,String icon,String title,String detail,Runnable action){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(11),dp(8),dp(12),dp(8));GradientDrawable bg=new GradientDrawable();bg.setColor(card);bg.setCornerRadius(dp(17));bg.setStroke(dp(1),darkMode?0xff30343d:0xffe8eaf0);row.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(darkMode?0x22ffffff:0x16000000),bg,null));LinearLayout.LayoutParams rowLp=new LinearLayout.LayoutParams(-1,dp(66));rowLp.bottomMargin=dp(6);parent.addView(row,rowLp);
        TextView glyph=new TextView(this);glyph.setText(icon);glyph.setTextSize(19);glyph.setGravity(Gravity.CENTER);glyph.setTextColor(ACCENTS[themeIndex]);glyph.setBackground(roundBackground(darkMode?0xff3b252b:0xffffeaeb,dp(14)));row.addView(glyph,new LinearLayout.LayoutParams(dp(42),dp(42)));
        LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);copy.setPadding(dp(12),0,dp(8),0);TextView name=new TextView(this);name.setText(title);name.setTextSize(14);name.setTypeface(null,1);name.setTextColor(primary);name.setSingleLine(true);copy.addView(name);TextView caption=new TextView(this);caption.setText(detail);caption.setTextSize(11);caption.setTextColor(secondary);caption.setSingleLine(true);caption.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams captionLp=new LinearLayout.LayoutParams(-1,-2);captionLp.topMargin=dp(2);copy.addView(caption,captionLp);row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));TextView arrow=new TextView(this);arrow.setText("›");arrow.setTextSize(23);arrow.setTextColor(secondary);arrow.setGravity(Gravity.CENTER);row.addView(arrow,new LinearLayout.LayoutParams(dp(22),dp(38)));
        row.setContentDescription(title+". "+detail);row.setOnClickListener(v->{menu.dismiss();new Handler(Looper.getMainLooper()).postDelayed(action,90);});
    }
    private void checkForUpdate(){checkForUpdate(false);}
    private void checkForUpdate(boolean manual){
        if(updateCheckInProgress)return;updateCheckInProgress=true;
        new Thread(()->{
            HttpURLConnection connection=null;
            try{
                connection=(HttpURLConnection)new URL(LATEST_RELEASE_API).openConnection();
                connection.setRequestMethod("GET");connection.setConnectTimeout(10000);connection.setReadTimeout(10000);
                connection.setRequestProperty("Accept","application/vnd.github+json");connection.setRequestProperty("User-Agent","Mraprguild-Browser-Android");
                int status=connection.getResponseCode();
                if(status!=200)throw new java.io.IOException("GitHub returned HTTP "+status);
                StringBuilder json=new StringBuilder();try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream(),StandardCharsets.UTF_8))){String line;while((line=reader.readLine())!=null)json.append(line);}
                JSONObject release=new JSONObject(json.toString());String tag=release.optString("tag_name","").trim();
                if(tag.startsWith("v")||tag.startsWith("V"))tag=tag.substring(1);
                if(tag.isEmpty())throw new java.io.IOException("Missing GitHub release version");
                if(!isNewerVersion(tag,APP_VERSION)){
                    if(manual)runOnUiThread(()->Toast.makeText(this,"Mraprguild Browser is up to date.",Toast.LENGTH_SHORT).show());
                    return;
                }
                String version=tag;String notes=release.optString("body","").trim();
                runOnUiThread(()->presentUpdateDialog(version,notes));
            }catch(Exception e){
                if(manual)runOnUiThread(()->Toast.makeText(this,"Could not check GitHub for updates. Check your internet connection.",Toast.LENGTH_LONG).show());
            }finally{if(connection!=null)connection.disconnect();updateCheckInProgress=false;}
        },"browser-update-check").start();
    }
    private void presentUpdateDialog(String version,String notes){
        pendingUpdateVersion=version;pendingUpdateNotes=notes;
        if(!activityResumed||isFinishing()||updateDialogShown)return;
        updateDialogShown=true;pendingUpdateVersion="";pendingUpdateNotes="";showUpdateDialog(version,notes);
    }
    private void registerUpdateDownloadReceiver(){
        updateDownloadReceiver=new BroadcastReceiver(){
            @Override public void onReceive(Context context,Intent intent){
                if(!DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction()))return;
                long completed=intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID,-1L);
                if(completed==prefs.getLong("update_download_id",-1L)&&activityResumed&&getPackageManager().canRequestPackageInstalls())handleUpdateDownload(completed);
            }
        };
        IntentFilter filter=new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(updateDownloadReceiver,filter,Context.RECEIVER_EXPORTED);
        else registerReceiver(updateDownloadReceiver,filter);
        updateReceiverRegistered=true;
    }

    private void requestUpdateInstall(String version){
        if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
            prefs.edit().putBoolean("update_install_permission_pending",true).putString("update_install_version",version).apply();
            try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
            catch(Exception e){prefs.edit().remove("update_install_permission_pending").remove("update_prompted_"+version).apply();Toast.makeText(this,"Open Android Settings and allow installs for Mraprguild Browser.",Toast.LENGTH_LONG).show();}
            return;
        }
        enqueueUpdateDownload(version);
    }

    private void enqueueUpdateDownload(String version){
        long previous=prefs.getLong("update_download_id",-1L);
        if(previous!=-1L){
            DownloadManager manager=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);
            try( android.database.Cursor cursor=manager.query(new DownloadManager.Query().setFilterById(previous)) ){
                if(cursor!=null&&cursor.moveToFirst()){
                    int status=cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    if(status==DownloadManager.STATUS_PENDING||status==DownloadManager.STATUS_RUNNING||status==DownloadManager.STATUS_PAUSED){
                        Toast.makeText(this,"Browser update is already downloading.",Toast.LENGTH_SHORT).show();return;
                    }
                }
            }catch(Exception ignored){}
            prefs.edit().remove("update_download_id").apply();
        }
        boolean arm64=false;
        for(String abi:Build.SUPPORTED_ABIS)if("arm64-v8a".equals(abi)){arm64=true;break;}
        String apkName=arm64?"app-arm64-v8a-release.apk":"app-armeabi-v7a-release.apk";
        String downloadUrl="https://github.com/Mraprguild/Chromium-Browser/releases/download/v"+version+"/"+apkName;
        try{
            DownloadManager.Request request=new DownloadManager.Request(Uri.parse(downloadUrl));
            request.setTitle("Mraprguild Browser v"+version);
            request.setDescription("Downloading browser update. Android will ask you to confirm installation.");
            request.setMimeType("application/vnd.android.package-archive");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            request.setDestinationInExternalFilesDir(this,android.os.Environment.DIRECTORY_DOWNLOADS,"MraprguildBrowser-v"+version+".apk");
            long id=((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(request);
            prefs.edit().putLong("update_download_id",id).putString("update_download_version",version).apply();
            Toast.makeText(this,"Update download started. You can continue browsing.",Toast.LENGTH_LONG).show();
        }catch(Exception e){Toast.makeText(this,"Could not start the update download.",Toast.LENGTH_LONG).show();}
    }

    private void handleUpdateDownload(long id){
        DownloadManager manager=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);
        try(android.database.Cursor cursor=manager.query(new DownloadManager.Query().setFilterById(id))){
            if(cursor==null||!cursor.moveToFirst())return;
            int status=cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            if(status==DownloadManager.STATUS_FAILED){
                int reason=cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                prefs.edit().remove("update_download_id").apply();
                Toast.makeText(this,"Update download failed (code "+reason+"). Try again from the release page.",Toast.LENGTH_LONG).show();
                return;
            }
            if(status!=DownloadManager.STATUS_SUCCESSFUL)return;
        }catch(Exception e){return;}
        Uri apkUri=manager.getUriForDownloadedFile(id);
        if(apkUri==null){prefs.edit().remove("update_download_id").apply();Toast.makeText(this,"Downloaded update file is unavailable.",Toast.LENGTH_LONG).show();return;}
        if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls())return;
        String version=prefs.getString("update_download_version","");
        prefs.edit().remove("update_download_id").remove("update_install_permission_pending").apply();
        try{
            Intent install=new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(apkUri,"application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(install);
        }catch(Exception e){
            prefs.edit().putString("update_install_version",version).apply();
            Toast.makeText(this,"Android could not open the installer. Open the completed APK from Downloads.",Toast.LENGTH_LONG).show();
        }
    }

    private boolean isNewerVersion(String candidate,String installed){
        try{String[] a=candidate.split("\\."),b=installed.split("\\.");int n=Math.max(a.length,b.length);for(int i=0;i<n;i++){int av=i<a.length?Integer.parseInt(a[i].replaceAll("[^0-9].*$","")):0;int bv=i<b.length?Integer.parseInt(b[i].replaceAll("[^0-9].*$","")):0;if(av>bv)return true;if(av<bv)return false;}}catch(Exception ignored){}return false;
    }
    private void showUpdateDialog(String version,String notes){
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(18),dp(8),dp(18),dp(8));
        TextView badge=new TextView(this);badge.setText("M   Mraprguild Browser  ·  v"+version);badge.setTextSize(15);badge.setTypeface(null,1);badge.setTextColor(ACCENTS[themeIndex]);badge.setPadding(dp(12),dp(10),dp(12),dp(10));badge.setBackground(roundBackground(darkMode?0xff302027:0xffffeeee,dp(14)));content.addView(badge);
        TextView summary=new TextView(this);summary.setText("A newer public version is available on GitHub.");summary.setTextSize(14);summary.setTextColor(darkMode?Color.WHITE:0xff202124);summary.setPadding(0,0,0,dp(8));content.addView(summary);
        if(!notes.isEmpty()){TextView heading=new TextView(this);heading.setText("WHAT'S NEW");heading.setTextSize(11);heading.setTypeface(null,1);heading.setTextColor(ACCENTS[themeIndex]);heading.setPadding(0,dp(12),0,dp(4));content.addView(heading);TextView detail=new TextView(this);detail.setText(notes);detail.setMaxLines(5);detail.setTextSize(12);detail.setTextColor(darkMode?0xffc4c8d0:0xff555b65);content.addView(detail);}
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Browser update available").setView(content).setPositiveButton("Download & install",(d,which)->requestUpdateInstall(version)).setNegativeButton("Later",null).setNeutralButton("Release page",(d,which)->openExternal("https://github.com/Mraprguild/Chromium-Browser/releases/tag/v"+version)).create();
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(ACCENTS[themeIndex]);dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(darkMode?0xffc4c8d0:0xff555b65);dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(ACCENTS[themeIndex]);
        View surface=dialog.getWindow().getDecorView();surface.setAlpha(0f);surface.setScaleX(.94f);surface.setScaleY(.94f);surface.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(280).setInterpolator(new DecelerateInterpolator()).start();
    }
    private GradientDrawable roundBackground(int color,int radius){GradientDrawable drawable=new GradientDrawable();drawable.setColor(color);drawable.setCornerRadius(radius);return drawable;}
    private void addMenuTile(LinearLayout parent,String icon,String label,Runnable action){LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);tile.setPadding(dp(8),dp(12),dp(8),dp(12));tile.setBackgroundColor(darkMode?0xff20232a:0xfff1f3f5);TextView symbol=new TextView(this);symbol.setText(icon);symbol.setTextSize(22);symbol.setGravity(Gravity.CENTER);symbol.setTextColor(ACCENTS[themeIndex]);tile.addView(symbol);TextView title=new TextView(this);title.setText(label);title.setTextSize(12);title.setGravity(Gravity.CENTER);title.setTextColor(darkMode?Color.WHITE:0xff202124);tile.addView(title);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(76),1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));parent.addView(tile,lp);tile.setOnClickListener(v->action.run());}
    private void showSettings(){
        if(settingsDialog!=null&&settingsDialog.isShowing())settingsDialog.dismiss();
        int pageColor=darkMode?0xff111318:0xfff7f8fa;
        int cardColor=darkMode?0xff1d2026:Color.WHITE;
        int primary=darkMode?0xfff5f6f8:0xff17191d;
        int secondary=darkMode?0xffb5bbc6:0xff646b77;
        int accent=ACCENTS[themeIndex];
        LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(16),dp(8),dp(16),0);page.setBackgroundColor(pageColor);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(10),dp(7),dp(16),dp(7));header.setBackground(roundBackground(cardColor,dp(28)));
        Button back=smallButton("‹");back.setTextSize(30);back.setTextColor(primary);back.setContentDescription("Back");header.addView(back,new LinearLayout.LayoutParams(dp(42),dp(48)));
        View separator=new View(this);separator.setBackgroundColor(darkMode?0xff41454e:0xffdfe2e8);LinearLayout.LayoutParams sepLp=new LinearLayout.LayoutParams(dp(1),dp(28));sepLp.setMargins(dp(7),0,dp(12),0);header.addView(separator,sepLp);
        TextView brand=new TextView(this);brand.setText("M");brand.setTextSize(24);brand.setTypeface(null,1);brand.setTextColor(accent);brand.setGravity(Gravity.CENTER);header.addView(brand,new LinearLayout.LayoutParams(dp(32),-2));
        TextView title=new TextView(this);title.setText("Settings");title.setTextSize(20);title.setTypeface(null,1);title.setTextColor(primary);LinearLayout.LayoutParams titleLp=new LinearLayout.LayoutParams(0,-2,1);titleLp.leftMargin=dp(10);header.addView(title,titleLp);
        TextView version=new TextView(this);version.setText(APP_VERSION);version.setTextSize(11);version.setTextColor(secondary);header.addView(version);
        page.addView(header,new LinearLayout.LayoutParams(-1,dp(62)));
        android.widget.FrameLayout progressFrame=new android.widget.FrameLayout(this);progressFrame.setBackground(roundBackground(darkMode?0xff343841:0xffe1e4e9,dp(4)));LinearLayout.LayoutParams progressLp=new LinearLayout.LayoutParams(-1,dp(4));progressLp.setMargins(dp(18),dp(10),dp(18),dp(8));page.addView(progressFrame,progressLp);View progressMark=new View(this);progressMark.setBackground(roundBackground(accent,dp(4)));android.widget.FrameLayout.LayoutParams markLp=new android.widget.FrameLayout.LayoutParams(0,-1,Gravity.LEFT);progressFrame.addView(progressMark,markLp);progressFrame.post(()->{android.view.ViewGroup.LayoutParams lp=progressMark.getLayoutParams();lp.width=progressFrame.getWidth()/2;progressMark.setLayoutParams(lp);});
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setPadding(0,dp(2),0,dp(12));LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);scroll.addView(content);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        addSettingsSection(content,"GENERAL","Search and page behavior",cardColor,primary,secondary,()->{
            addSettingsAction(cardColor,primary,secondary,"⌕","Search engine",prefs.getString("search_engine","Google"),"Google, DuckDuckGo, Bing, Brave or Gemini Web",this::chooseEngine);
        addSettingsAction(cardColor,primary,secondary,"⌂","Home page",homePage().isEmpty()?"Mraprguild Start Page":homePage(),"Use the animated start page or enter a custom HTTPS URL",this::editHome);
            addSettingsToggle(cardColor,primary,secondary,"▣","Desktop site","Request desktop layout and desktop user agent",prefs.getBoolean("desktop_mode",false),enabled->{prefs.edit().putBoolean("desktop_mode",enabled).apply();reopenCurrent();});
            addSettingsToggle(cardColor,primary,secondary,"</>","JavaScript","Allow websites to run scripts",prefs.getBoolean("javascript",true),enabled->{prefs.edit().putBoolean("javascript",enabled).apply();reopenCurrent();});
            addSettingsToggle(cardColor,primary,secondary,"♫","Background audio","Keep supported web audio playing with lock-screen controls",prefs.getBoolean("background_audio",true),enabled->{prefs.edit().putBoolean("background_audio",enabled).apply();reopenCurrent();});
            addSettingsToggle(cardColor,primary,secondary,"⟳","Auto-rotate video","Rotate full-screen video using device sensors, even if Android auto-rotate is off",prefs.getBoolean("video_auto_rotate",true),enabled->prefs.edit().putBoolean("video_auto_rotate",enabled).apply());
        });
        addSettingsSection(content,"PRIVACY & SECURITY","Control site data and protection",cardColor,primary,secondary,()->{
            addSettingsToggle(cardColor,primary,secondary,"◇","Ad and tracker protection","Block known trackers using GeckoView protection",prefs.getBoolean("adblock",true),enabled->{prefs.edit().putBoolean("adblock",enabled).apply();reopenCurrent();});
            boolean safeBrowsing=prefs.getBoolean("safe_browsing_enabled",false);String safeState=safeBrowsing?"Enabled":"Configure backend";
            addSettingsAction(cardColor,primary,secondary,"⛨","Google Safe Browsing",safeState,"Check each website navigation using your HTTPS backend",this::showSafeBrowsingSettings);
            int dnsIndex=dnsProviderIndex(prefs.getString("dns_provider","System DNS"));
            addSettingsAction(cardColor,primary,secondary,"⌁","DNS provider",DNS_NAMES[dnsIndex],dnsIndex==0?"Use the DNS provider selected by Android":(isCustomDns(dnsIndex)?dnsResolverUrl(dnsIndex):("Secure browser DNS · "+DNS_PRIMARY[dnsIndex]+" / "+DNS_SECONDARY[dnsIndex])),this::showDnsProviderPicker);
            addSettingsToggle(cardColor,primary,secondary,"♧","Private browsing","Private session; websites can still see your connection",privateMode,enabled->{if(privateMode!=enabled)togglePrivateMode();refreshSettingsIfVisible();});
            addSettingsAction(cardColor,primary,secondary,"▤","Clear browsing data","History, cookies and cache","Remove stored website data",this::confirmClearData);
        });
        addSettingsSection(content,"DESIGN & APPEARANCE","Interface templates, backgrounds and Android system light/dark mode",cardColor,primary,secondary,()->{
            addSettingsAction(cardColor,primary,secondary,"◉","Interface template",THEMES[themeIndex],"30 visual templates with colors and browser chrome styling",this::chooseTheme);
        });
        addSettingsSection(content,"SITE PERMISSIONS","Manage Android access",cardColor,primary,secondary,()->{
            addSettingsAction(cardColor,primary,secondary,"⌖","Location, camera and microphone","Manage","Review current Android permission access",this::permissionStatus);
            addSettingsAction(cardColor,primary,secondary,"♧","Notifications",Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED?"Allowed":"Not allowed","Android notification permission",this::requestNotifications);
        });
        addSettingsSection(content,"DOWNLOADS & STORAGE","Files saved on your device",cardColor,primary,secondary,()->{
            addSettingsAction(cardColor,primary,secondary,"⇩","Downloads","Download history","Files save to Download/Mraprguild Browser; tap a row to preview",this::showDownloadManager);
            addSettingsAction(cardColor,primary,secondary,"ⓘ","About Mraprguild Browser","Version "+APP_VERSION,"Browser engine and app details",this::showAbout);
        });
        LinearLayout footer=new LinearLayout(this);footer.setGravity(Gravity.CENTER);footer.setPadding(dp(2),dp(4),dp(2),dp(8));footer.setBackgroundColor(pageColor);
        footer.addView(actionButton("‹",this::navigateBack),weight());footer.addView(actionButton("›",this::navigateForward),weight());footer.addView(actionButton("⌂",()->{dialogCloseSettings();goHome();}),weight());footer.addView(actionButton("⟳",this::reloadCurrentPage),weight());page.addView(footer,new LinearLayout.LayoutParams(-1,dp(56)));
        Dialog dialog=new Dialog(this);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);dialog.setContentView(page);dialog.setCancelable(true);settingsDialog=dialog;
        Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawable(new ColorDrawable(pageColor));window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);window.setStatusBarColor(pageColor);window.setNavigationBarColor(pageColor);window.getDecorView().setSystemUiVisibility(darkMode?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
        back.setOnClickListener(v->dialog.dismiss());dialog.setOnDismissListener(d->{if(settingsDialog==dialog)settingsDialog=null;applyTheme();});
        dialog.show();if(window!=null)window.setLayout(-1,-1);page.setAlpha(0f);page.setTranslationY(dp(18));page.animate().alpha(1f).translationY(0).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
        for(int i=0;i<content.getChildCount();i++){View section=content.getChildAt(i);section.setAlpha(0f);section.setTranslationY(dp(14));section.animate().alpha(1f).translationY(0).setStartDelay(Math.min(i*45,225)).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();}
    }
    private void dialogCloseSettings(){if(settingsDialog!=null)settingsDialog.dismiss();}
    private void refreshSettingsIfVisible(){if(settingsDialog!=null&&settingsDialog.isShowing()){settingsDialog.dismiss();new Handler(Looper.getMainLooper()).postDelayed(this::showSettings,120);}}
    private void addSettingsSection(LinearLayout parent,String title,String detail,int cardColor,int primary,int secondary,Runnable rows){
        LinearLayout section=new LinearLayout(this);section.setOrientation(LinearLayout.VERTICAL);TextView heading=new TextView(this);heading.setText(title);heading.setTextSize(12);heading.setTypeface(null,1);heading.setTextColor(secondary);heading.setPadding(dp(2),dp(16),dp(2),dp(2));section.addView(heading);
        View underline=new View(this);underline.setBackground(roundBackground(ACCENTS[themeIndex],dp(3)));LinearLayout.LayoutParams lineLp=new LinearLayout.LayoutParams(dp(38),dp(3));lineLp.setMargins(dp(2),dp(4),0,dp(5));section.addView(underline,lineLp);
        TextView subtitle=new TextView(this);subtitle.setText(detail);subtitle.setTextSize(12);subtitle.setTextColor(secondary);subtitle.setPadding(dp(2),0,dp(2),dp(8));section.addView(subtitle);
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);GradientDrawable shape=new GradientDrawable();shape.setColor(cardColor);shape.setCornerRadius(dp(20));shape.setStroke(dp(1),darkMode?0xff343841:0xffdfe3e9);card.setBackground(shape);activeSettingsCard=card;rows.run();activeSettingsCard=null;section.addView(card);parent.addView(section,new LinearLayout.LayoutParams(-1,-2));
    }
    private void addSettingsAction(int cardColor,int primary,int secondary,String icon,String title,String value,String detail,Runnable action){
        LinearLayout card=findLastSettingsCard();if(card==null)return;LinearLayout row=settingsRow(primary,secondary,icon,title,detail);TextView state=new TextView(this);state.setText(value+"   ›");state.setTextSize(12);state.setTextColor(secondary);state.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);state.setMaxWidth(dp(150));row.addView(state,new LinearLayout.LayoutParams(-2,-2));row.setOnClickListener(v->action.run());addSettingsRowDivider(card,row,primary);
    }
    private LinearLayout activeSettingsCard;
    private LinearLayout findLastSettingsCard(){return activeSettingsCard;}
    private LinearLayout settingsRow(int primary,int secondary,String icon,String title,String detail){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(10),dp(12),dp(10));TextView glyph=new TextView(this);glyph.setText(icon);glyph.setTextSize(20);glyph.setGravity(Gravity.CENTER);glyph.setTextColor(ACCENTS[themeIndex]);glyph.setBackground(roundBackground(darkMode?0xff342127:0xffffeeee,dp(14)));row.addView(glyph,new LinearLayout.LayoutParams(dp(38),dp(38)));
        LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);copy.setPadding(dp(12),0,dp(8),0);TextView name=new TextView(this);name.setText(title);name.setTextSize(14);name.setTypeface(null,1);name.setTextColor(primary);copy.addView(name);TextView summary=new TextView(this);summary.setText(detail);summary.setTextSize(11);summary.setTextColor(secondary);summary.setMaxLines(2);copy.addView(summary);row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));return row;
    }
    private void addSettingsToggle(int cardColor,int primary,int secondary,String icon,String title,String detail,boolean checked,java.util.function.Consumer<Boolean> change){
        LinearLayout card=findLastSettingsCard();if(card==null)return;LinearLayout row=settingsRow(primary,secondary,icon,title,detail);Switch toggle=new Switch(this);toggle.setChecked(checked);toggle.setContentDescription(title);toggle.setThumbTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{ACCENTS[themeIndex],darkMode?0xffc3c8d1:0xffaab0bb}));toggle.setTrackTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked},new int[]{}},new int[]{darkMode?0xff7c3239:0xffffd6d9,darkMode?0xff444852:0xffdfe2e7}));row.addView(toggle);toggle.setOnCheckedChangeListener((button,isChecked)->change.accept(isChecked));row.setOnClickListener(v->toggle.setChecked(!toggle.isChecked()));addSettingsRowDivider(card,row,primary);
    }
    private void addSettingsRowDivider(LinearLayout card,LinearLayout row,int primary){if(card.getChildCount()>0){View divider=new View(this);divider.setBackgroundColor(darkMode?0xff343841:0xffe7e9ed);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.setMargins(dp(12),0,dp(12),0);card.addView(divider,lp);}card.addView(row);}
    private void chooseEngine(){int checked=0;String current=prefs.getString("search_engine","Google");for(int i=0;i<ENGINES.length;i++)if(ENGINES[i].equals(current))checked=i;new AlertDialog.Builder(this).setTitle("Search engine").setSingleChoiceItems(ENGINES,checked,(d,i)->{prefs.edit().putString("search_engine",ENGINES[i]).apply();d.dismiss();refreshSettingsIfVisible();}).setNegativeButton("Cancel",null).show();}
    private void editHome(){EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Blank = Mraprguild start page");input.setText(homePage());new AlertDialog.Builder(this).setTitle("Home page").setMessage("Use the animated start page or enter a custom HTTPS home address.").setView(input).setNegativeButton("Cancel",null).setNeutralButton("Use start page",(d,w)->{prefs.edit().remove("home_page").apply();refreshSettingsIfVisible();goHome();}).setPositiveButton("Save",(d,w)->{String value=input.getText().toString().trim();if(value.isEmpty()){prefs.edit().remove("home_page").apply();refreshSettingsIfVisible();goHome();}else if(isHttps(value)){prefs.edit().putString("home_page",value).apply();refreshSettingsIfVisible();goHome();}else Toast.makeText(this,"Enter a valid HTTPS address",Toast.LENGTH_SHORT).show();}).show();}
    private void chooseTheme(){
        ScrollView scroll=new ScrollView(this);LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);grid.setPadding(dp(14),dp(8),dp(14),dp(14));scroll.addView(grid);
        TextView intro=new TextView(this);intro.setText("Choose a browser interface template. Templates style the address bar and toolbar; system light or dark mode stays automatic.");intro.setTextSize(13);intro.setTextColor(darkMode?0xffc4c8d0:0xff555b65);intro.setPadding(dp(4),dp(4),dp(4),dp(12));grid.addView(intro);
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.HORIZONTAL);grid.addView(actions,new LinearLayout.LayoutParams(-1,-2));
        addMenuTile(actions,"▧","Choose background image",()->{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.setType("image/*");pick.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(pick,4112);});
        addMenuTile(actions,"↺","Use included artwork",()->{File old=new File(getFilesDir(),"browser_chrome_background.jpg");if(old.exists())old.delete();prefs.edit().remove("custom_background_file").putBoolean("use_builtin_background",true).apply();applyTheme();refreshSettingsIfVisible();Toast.makeText(this,"Original Mraprguild artwork applied",Toast.LENGTH_SHORT).show();});
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Interface templates · 30 styles").setView(scroll).setNegativeButton("Close",null).create();
        for(int i=0;i<THEMES.length;i+=2){LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);grid.addView(row,new LinearLayout.LayoutParams(-1,-2));addThemeTile(row,i,dialog);if(i+1<THEMES.length)addThemeTile(row,i+1,dialog);}
        dialog.show();
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);if(requestCode!=4112||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        try(InputStream in=getContentResolver().openInputStream(data.getData())){BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;try(InputStream probe=getContentResolver().openInputStream(data.getData())){BitmapFactory.decodeStream(probe,null,bounds);}int sample=1;while(bounds.outWidth/sample>2048||bounds.outHeight/sample>2048)sample*=2;BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=sample;Bitmap bitmap=BitmapFactory.decodeStream(in,null,opts);if(bitmap==null)throw new IllegalArgumentException("Image could not be decoded");File file=new File(getFilesDir(),"browser_chrome_background.jpg");try(FileOutputStream out=new FileOutputStream(file)){bitmap.compress(Bitmap.CompressFormat.JPEG,86,out);}bitmap.recycle();prefs.edit().putString("custom_background_file",file.getAbsolutePath()).putBoolean("use_builtin_background",false).apply();applyTheme();refreshSettingsIfVisible();Toast.makeText(this,"Custom browser background saved",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Could not use that image",Toast.LENGTH_LONG).show();}
    }
    private Drawable toolbarArtwork(){
        Bitmap bitmap=null;String custom=prefs.getString("custom_background_file","");if(!custom.isEmpty()){BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=2;bitmap=BitmapFactory.decodeFile(custom,options);}
        if(bitmap==null&&prefs.getBoolean("use_builtin_background",false)){BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=2;bitmap=BitmapFactory.decodeResource(getResources(),R.drawable.browser_background,options);}
        if(bitmap==null){int base=darkMode?0xff17191f:0xfff4f5f7;return new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{base,blendColor(base,ACCENTS[themeIndex]),base});}
        BitmapDrawable art=new BitmapDrawable(getResources(),bitmap);art.setGravity(Gravity.FILL);ColorDrawable tint=new ColorDrawable(darkMode?0x990b0d12:0x66ffffff);return new LayerDrawable(new Drawable[]{art,tint});
    }
    private int blendColor(int base,int accent){int r=(Color.red(base)*3+Color.red(accent))/4,g=(Color.green(base)*3+Color.green(accent))/4,b=(Color.blue(base)*3+Color.blue(accent))/4;return Color.rgb(r,g,b);}
    private void clearLegacyGeminiApiKey(){
        getSharedPreferences("gemini_secure",MODE_PRIVATE).edit().clear().commit();
        try{KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);if(store.containsAlias("mraprguild_gemini_aes"))store.deleteEntry("mraprguild_gemini_aes");}catch(Exception ignored){}
    }
    private void addThemeTile(LinearLayout row,int index,AlertDialog dialog){
        LinearLayout tile=new LinearLayout(this);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(10),dp(8),dp(8),dp(8));tile.setBackground(roundBackground(darkMode?0xff20232a:Color.WHITE,dp(16)));
        LinearLayout.LayoutParams tileLp=new LinearLayout.LayoutParams(0,dp(58),1);tileLp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(tile,tileLp);
        TextView swatch=new TextView(this);swatch.setText("M");swatch.setTypeface(null,1);swatch.setTextSize(18);swatch.setTextColor(Color.WHITE);swatch.setGravity(Gravity.CENTER);swatch.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{ACCENTS[index],blendColor(ACCENTS[index],0xff101116)}));tile.addView(swatch,new LinearLayout.LayoutParams(dp(42),dp(42)));
        TextView label=new TextView(this);label.setText(THEMES[index]+(index==themeIndex?"  ✓":""));label.setTextSize(12);label.setTypeface(null,index==themeIndex?1:0);label.setTextColor(darkMode?Color.WHITE:0xff202124);label.setMaxLines(1);label.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams labelLp=new LinearLayout.LayoutParams(0,-2,1);labelLp.leftMargin=dp(4);tile.addView(label,labelLp);
        tile.setContentDescription(THEMES[index]+" interface template");tile.setOnClickListener(v->{themeIndex=index;prefs.edit().putInt("theme_index",index).putBoolean("use_builtin_background",false).apply();applyTheme();dialog.dismiss();refreshSettingsIfVisible();});
    }

    private void togglePrivateMode(){privateMode=!privateMode;prefs.edit().putBoolean("private_mode",privateMode).apply();openBrowserSession(privateMode?homePage():homePage());Toast.makeText(this,privateMode?"Private session started. Your network address is still visible to sites.":"Private session ended",Toast.LENGTH_LONG).show();applyTheme();}
    private void reopenCurrent(){String url=currentUrl();openBrowserSession(url);}
    private String currentUrl(){return address==null||address.getText().length()==0?(homePage().isEmpty()?"about:blank":homePage()):address.getText().toString();}
    private void saveBookmark(){String url=currentUrl();if(url.isEmpty()||"about:blank".equalsIgnoreCase(url)){Toast.makeText(this,"Open a page before saving a bookmark",Toast.LENGTH_SHORT).show();return;}Set<String> saved=new LinkedHashSet<>(prefs.getStringSet(BOOKMARKS,new LinkedHashSet<>()));saved.add(url);prefs.edit().putStringSet(BOOKMARKS,saved).apply();Toast.makeText(this,"Bookmark saved",Toast.LENGTH_SHORT).show();}
    private void showBookmarks(){List<String> list=new ArrayList<>(prefs.getStringSet(BOOKMARKS,new LinkedHashSet<>()));if(list.isEmpty()){Toast.makeText(this,"No bookmarks yet",Toast.LENGTH_SHORT).show();return;}new AlertDialog.Builder(this).setTitle("Bookmarks").setItems(list.toArray(new String[0]),(d,i)->navigate(list.get(i))).setNegativeButton("Close",null).setNeutralButton("Remove all",(d,i)->prefs.edit().remove(BOOKMARKS).apply()).show();}
    private void sharePage(){Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,currentUrl());startActivity(Intent.createChooser(i,"Share page"));}
    private void confirmClearData(){new AlertDialog.Builder(this).setTitle("Clear browsing data?").setMessage("Clear GeckoView website data, cookies, cache, and current session history? Open tabs will close.").setNegativeButton("Cancel",null).setPositiveButton("Clear",(d,w)->runtime.getStorageController().clearData(org.mozilla.geckoview.StorageController.ClearFlags.ALL).accept(value->runOnUiThread(()->{closeAllBrowserTabs();privateMode=false;addBrowserTab();Toast.makeText(this,"Browsing data cleared",Toast.LENGTH_SHORT).show();}),error->runOnUiThread(()->Toast.makeText(this,"Could not clear all browser data",Toast.LENGTH_SHORT).show()))).show();}
    private boolean locationPermissionGranted(){
        return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
    }
    private boolean browserPermissionsGranted(){
        return locationPermissionGranted()
            &&checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED
            &&checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED
            &&(Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED);
    }
    private void showInitialPermissionSetup(){
        if(isFinishing()||prefs.getBoolean("permission_setup_shown",false))return;
        prefs.edit().putBoolean("permission_setup_shown",true).apply();
        if(browserPermissionsGranted()){showPermissionsReadyDialog();return;}
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(20),dp(4),dp(20),dp(4));
        TextView intro=new TextView(this);intro.setText("Choose the browser permissions you want to enable. Android will show its own permission prompt, and websites must still ask before using sensitive features.");intro.setTextSize(14);intro.setTextColor(darkMode?0xffc8cbd3:0xff626773);intro.setLineSpacing(dp(3),1f);content.addView(intro);
        ScrollView list=new ScrollView(this);list.setFillViewport(false);list.setVerticalScrollBarEnabled(false);LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams listLp=new LinearLayout.LayoutParams(-1,dp(280));listLp.topMargin=dp(10);list.addView(rows);content.addView(list,listLp);
        addPermissionSummaryRow(rows,"⌖","Location","Share your location with sites only after their prompt.",locationPermissionGranted()?"Allowed":"Ask when needed");
        addPermissionSummaryRow(rows,"◉","Camera","Use camera for websites you choose.",allowed(Manifest.permission.CAMERA));
        addPermissionSummaryRow(rows,"♩","Microphone","Use microphone for websites you choose.",allowed(Manifest.permission.RECORD_AUDIO));
        addPermissionSummaryRow(rows,"♧","Notifications","Show download and browser update status.",Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED?"Allowed":"Optional");
        addPermissionSummaryRow(rows,"⇩","Files & downloads","Downloads are saved by Android Download Manager. No broad storage access is needed.","System managed");
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Browser permissions")
            .setView(content)
            .setPositiveButton("Continue",(d,w)->requestInitialBrowserPermissions())
            .setNegativeButton("Not now",null).create();
        dialog.show();
    }
    private void addPermissionSummaryRow(LinearLayout list,String icon,String title,String detail,String status){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(11),dp(9),dp(11),dp(9));row.setBackground(roundBackground(darkMode?0xff252832:0xfff2f3f6,dp(15)));LinearLayout.LayoutParams rowLp=new LinearLayout.LayoutParams(-1,-2);rowLp.bottomMargin=dp(7);list.addView(row,rowLp);
        TextView symbol=new TextView(this);symbol.setText(icon);symbol.setTextSize(20);symbol.setTextColor(ACCENTS[themeIndex]);symbol.setGravity(Gravity.CENTER);symbol.setBackground(roundBackground(darkMode?0xff382a31:0xffffe9ec,dp(13)));row.addView(symbol,new LinearLayout.LayoutParams(dp(42),dp(42)));
        LinearLayout copy=new LinearLayout(this);copy.setOrientation(LinearLayout.VERTICAL);copy.setPadding(dp(10),0,0,0);row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
        TextView name=new TextView(this);name.setText(title);name.setTextSize(13);name.setTypeface(null,1);name.setTextColor(darkMode?Color.WHITE:0xff202124);copy.addView(name);
        TextView info=new TextView(this);info.setText(detail);info.setTextSize(10);info.setTextColor(darkMode?0xffb6bdc7:0xff6b7079);info.setPadding(0,dp(2),0,0);copy.addView(info);
        TextView state=new TextView(this);state.setText(status);state.setTextSize(9);state.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);state.setTextColor(ACCENTS[themeIndex]);row.addView(state,new LinearLayout.LayoutParams(dp(78),-2));
    }
    private void requestInitialBrowserPermissions(){
        List<String> needed=new ArrayList<>();
        if(checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED)needed.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED)needed.add(Manifest.permission.ACCESS_FINE_LOCATION);
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED)needed.add(Manifest.permission.CAMERA);
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)needed.add(Manifest.permission.RECORD_AUDIO);
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)needed.add(Manifest.permission.POST_NOTIFICATIONS);
        if(needed.isEmpty())showPermissionsReadyDialog();
        else requestPermissions(needed.toArray(new String[0]),REQUEST_INITIAL_SETUP);
    }
    private void showPermissionsReadyDialog(){
        new AlertDialog.Builder(this).setTitle("Permissions ready")
            .setMessage("The requested browser permissions are granted. Websites must still ask before using camera, microphone or location. Downloads are handled by Android Download Manager and do not need broad storage access.")
            .setPositiveButton("Continue browsing",null).show();
    }
    private void showPermissionsPartialDialog(){
        new AlertDialog.Builder(this).setTitle("Permission choices saved")
            .setMessage("Some permissions were not granted. The browser can still work, and websites will request camera, microphone or location access when needed. You can change app permissions in Android Settings. Downloads use Android Download Manager and need no broad file permission.")
            .setPositiveButton("OK",null)
            .setNeutralButton("App settings",(d,w)->{try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(Exception ignored){}})
            .show();
    }

    private void permissionStatus(){
        String location=locationPermissionGranted()?"allowed":"not granted";
        String notifications=Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED?"allowed":"not granted";
        String s="Location: "+location+"\nCamera: "+allowed(Manifest.permission.CAMERA)+"\nMicrophone: "+allowed(Manifest.permission.RECORD_AUDIO)+"\nNotifications: "+notifications+"\nDownloads: Android Download Manager (no storage permission required)";
        new AlertDialog.Builder(this).setTitle("Android permission status").setMessage(s).setPositiveButton("OK",null)
            .setNeutralButton("App settings",(d,w)->{try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(Exception ignored){}})
            .show();
    }
    private String allowed(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED?"allowed":"not granted";}
    private void requestNotifications(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},4104);else Toast.makeText(this,"Notifications are available",Toast.LENGTH_SHORT).show();}
    private void purgeRetiredTunnelData(){
        deleteFile("wireguard-profile.enc");
        try{KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);if(store.containsAlias("mraprguild_browser_wireguard_config"))store.deleteEntry("mraprguild_browser_wireguard_config");}catch(Exception ignored){}
    }
    private void openExternal(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,"Could not open the link",Toast.LENGTH_SHORT).show();}}
    private void showDownloadManager(){
        if(downloadsDialog!=null&&downloadsDialog.isShowing()){downloadsDialog.dismiss();return;}
        int surface=darkMode?0xff17191f:0xfff5f6f8,card=darkMode?0xff22252d:Color.WHITE,text=darkMode?0xfff5f6f8:0xff202124,muted=darkMode?0xffaeb5c1:0xff666d78;
        Dialog dialog=new Dialog(this);dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);LinearLayout page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(18),dp(12),dp(18),dp(14));page.setBackground(roundBackground(surface,dp(26)));
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(2),dp(2),dp(2),dp(12));LinearLayout heading=new LinearLayout(this);heading.setOrientation(LinearLayout.VERTICAL);TextView title=new TextView(this);title.setText("Downloads");title.setTextSize(22);title.setTypeface(null,1);title.setTextColor(text);heading.addView(title);downloadsSummary=new TextView(this);downloadsSummary.setText("Checking transfers…");downloadsSummary.setTextSize(12);downloadsSummary.setTextColor(muted);LinearLayout.LayoutParams summaryLp=new LinearLayout.LayoutParams(-2,-2);summaryLp.topMargin=dp(2);heading.addView(downloadsSummary,summaryLp);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));Button close=smallButton("×");close.setTextSize(26);close.setContentDescription("Close downloads");header.addView(close,new LinearLayout.LayoutParams(dp(42),dp(42)));page.addView(header);
        View accentLine=new View(this);accentLine.setBackground(roundBackground(ACCENTS[themeIndex],dp(2)));LinearLayout.LayoutParams accentLp=new LinearLayout.LayoutParams(dp(48),dp(3));accentLp.bottomMargin=dp(10);page.addView(accentLine,accentLp);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);downloadsList=new LinearLayout(this);downloadsList.setOrientation(LinearLayout.VERTICAL);downloadsList.setPadding(0,dp(2),0,dp(8));scroll.addView(downloadsList);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        downloadsEmpty=new TextView(this);downloadsEmpty.setText("No downloads yet\nFiles saved by the browser will appear here.");downloadsEmpty.setTextSize(14);downloadsEmpty.setTextColor(muted);downloadsEmpty.setGravity(Gravity.CENTER);downloadsEmpty.setPadding(dp(16),dp(44),dp(16),dp(44));downloadsList.addView(downloadsEmpty);
        TextView privacy=new TextView(this);privacy.setText("Live status from Android Download Manager");privacy.setTextSize(10);privacy.setTextColor(muted);privacy.setGravity(Gravity.CENTER);privacy.setPadding(0,dp(7),0,0);page.addView(privacy);
        dialog.setContentView(page);dialog.setCancelable(true);downloadsDialog=dialog;downloadRows.clear();
        Window window=dialog.getWindow();if(window!=null){window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);android.view.WindowManager.LayoutParams attrs=window.getAttributes();attrs.width=-1;attrs.height=(int)(getResources().getDisplayMetrics().heightPixels*0.84f);attrs.gravity=Gravity.BOTTOM;attrs.dimAmount=0.52f;window.setAttributes(attrs);window.setNavigationBarColor(surface);}
        close.setOnClickListener(v->dialog.dismiss());dialog.setOnDismissListener(d->{if(downloadsRefreshTask!=null)downloadsHandler.removeCallbacks(downloadsRefreshTask);downloadsRefreshTask=null;downloadsDialog=null;downloadsList=null;downloadsSummary=null;downloadsEmpty=null;downloadRows.clear();});
        dialog.show();if(window!=null)window.setLayout(-1,(int)(getResources().getDisplayMetrics().heightPixels*0.84f));page.setAlpha(0f);page.setTranslationY(dp(18));page.animate().alpha(1f).translationY(0).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();
        refreshDownloads(dialog);scheduleDownloadRefresh(dialog);
    }

    private class DownloadProgressRow {
        final LinearLayout card;
        final TextView name,state,percent,details;
        final ProgressBar progress;
        long previousBytes=-1L,sampleAt=0L;
        double bytesPerSecond=0;
        DownloadProgressRow(long id,String title,String mime){
            int surface=darkMode?0xff22252d:Color.WHITE;card=new LinearLayout(MainActivity.this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(14),dp(12),dp(14),dp(12));GradientDrawable shape=roundBackground(surface,dp(18));shape.setStroke(dp(1),darkMode?0xff343841:0xffe2e5eb);card.setBackground(shape);
            LinearLayout topRow=new LinearLayout(MainActivity.this);topRow.setGravity(Gravity.CENTER_VERTICAL);TextView icon=new TextView(MainActivity.this);icon.setText("⇩");icon.setTextSize(18);icon.setGravity(Gravity.CENTER);icon.setTextColor(ACCENTS[themeIndex]);icon.setBackground(roundBackground(darkMode?0xff402329:0xffffe7e9,dp(14)));topRow.addView(icon,new LinearLayout.LayoutParams(dp(40),dp(40)));
            LinearLayout titleBox=new LinearLayout(MainActivity.this);titleBox.setOrientation(LinearLayout.VERTICAL);titleBox.setPadding(dp(11),0,dp(4),0);name=new TextView(MainActivity.this);name.setText(title);name.setTextSize(14);name.setTypeface(null,1);name.setTextColor(darkMode?Color.WHITE:0xff202124);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);titleBox.addView(name);state=new TextView(MainActivity.this);state.setTextSize(11);state.setTextColor(darkMode?0xffbdc3ce:0xff626a76);LinearLayout.LayoutParams stateLp=new LinearLayout.LayoutParams(-1,-2);stateLp.topMargin=dp(2);titleBox.addView(state,stateLp);topRow.addView(titleBox,new LinearLayout.LayoutParams(0,-2,1));percent=new TextView(MainActivity.this);percent.setTextSize(13);percent.setTypeface(null,1);percent.setTextColor(ACCENTS[themeIndex]);percent.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);topRow.addView(percent,new LinearLayout.LayoutParams(dp(48),dp(40)));card.addView(topRow);
            progress=new ProgressBar(MainActivity.this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENTS[themeIndex]));progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(darkMode?0xff3b3f48:0xffe7e9ed));LinearLayout.LayoutParams progressLp=new LinearLayout.LayoutParams(-1,dp(6));progressLp.topMargin=dp(11);card.addView(progress,progressLp);
            details=new TextView(MainActivity.this);details.setTextSize(11);details.setTextColor(darkMode?0xffaeb5c1:0xff666d78);details.setMaxLines(3);details.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams detailsLp=new LinearLayout.LayoutParams(-1,-2);detailsLp.topMargin=dp(7);card.addView(details,detailsLp);
        }
    }

    private void refreshDownloads(Dialog dialog){
        if(dialog!=downloadsDialog||!dialog.isShowing()||downloadsList==null)return;
        DownloadManager manager=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);Set<Long> seen=new LinkedHashSet<>();int count=0,active=0;
        try(Cursor cursor=manager.query(new DownloadManager.Query())){
            if(cursor!=null){int idCol=cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_ID),titleCol=cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE),statusCol=cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS),mimeCol=cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_MEDIA_TYPE),sizeCol=cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES),gotCol=cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR),timeCol=cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP),reasonCol=cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON);
                while(cursor.moveToNext()){
                    long id=cursor.getLong(idCol);seen.add(id);String file=cursor.getString(titleCol);if(file==null||file.trim().isEmpty())file="Downloaded file";String mime=cursor.getString(mimeCol);int status=cursor.getInt(statusCol),reason=cursor.getInt(reasonCol);long total=cursor.getLong(sizeCol),got=Math.max(0,cursor.getLong(gotCol)),modified=cursor.getLong(timeCol);DownloadProgressRow row=downloadRows.get(id);if(row==null){row=new DownloadProgressRow(id,file,mime);downloadRows.put(id,row);downloadsList.addView(row.card,0,new LinearLayout.LayoutParams(-1,-2));}
                    updateDownloadRow(row,id,file,mime,status,reason,total,got,modified);count++;if(status==DownloadManager.STATUS_RUNNING||status==DownloadManager.STATUS_PENDING||status==DownloadManager.STATUS_PAUSED)active++;
                }
            }
        }catch(Exception e){if(downloadsSummary!=null)downloadsSummary.setText("Could not refresh download status");return;}
        java.util.Iterator<Map.Entry<Long,DownloadProgressRow>> iterator=downloadRows.entrySet().iterator();while(iterator.hasNext()){Map.Entry<Long,DownloadProgressRow> entry=iterator.next();if(!seen.contains(entry.getKey())){downloadsList.removeView(entry.getValue().card);iterator.remove();}}
        if(downloadsSummary!=null)downloadsSummary.setText(count+" file"+(count==1?"":"s")+"  ·  "+active+" active");if(downloadsEmpty!=null)downloadsEmpty.setVisibility(count==0?View.VISIBLE:View.GONE);
    }

    private void updateDownloadRow(DownloadProgressRow row,long id,String title,String mime,int status,int reason,long total,long got,long modified){
        row.name.setText(title);String state=downloadStatusLabel(status);long now=SystemClock.elapsedRealtime();
        if(status==DownloadManager.STATUS_RUNNING&&row.previousBytes>=0&&now>row.sampleAt&&got>=row.previousBytes){double instant=(got-row.previousBytes)*1000.0/(now-row.sampleAt);if(instant>0)row.bytesPerSecond=row.bytesPerSecond<=0?instant:(row.bytesPerSecond*0.62+instant*0.38);else if(now-row.sampleAt>2500)row.bytesPerSecond=0;}
        row.previousBytes=got;row.sampleAt=now;boolean transfer=status==DownloadManager.STATUS_RUNNING||status==DownloadManager.STATUS_PENDING||status==DownloadManager.STATUS_PAUSED;int pct=total>0?(int)Math.min(100,(got*100.0)/total):(status==DownloadManager.STATUS_SUCCESSFUL?100:0);
        row.progress.setVisibility(transfer?View.VISIBLE:View.GONE);row.progress.setIndeterminate(transfer&&total<=0);if(total>0||status==DownloadManager.STATUS_SUCCESSFUL)row.progress.setProgress(pct,true);
        if(transfer){if(status==DownloadManager.STATUS_PENDING)state="Waiting to start";else if(status==DownloadManager.STATUS_PAUSED)state="Paused · "+downloadReasonLabel(reason);else state="Downloading now";row.percent.setText(total>0?pct+"%":"···");}
        else{row.state.setText(status==DownloadManager.STATUS_FAILED?downloadFailureLabel(reason):state);row.percent.setText(status==DownloadManager.STATUS_SUCCESSFUL?"✓":"!");}
        if(transfer)row.state.setText(state);
        StringBuilder info=new StringBuilder();info.append(formatFileSize(got));if(total>0)info.append(" of ").append(formatFileSize(total));if(status==DownloadManager.STATUS_RUNNING&&row.bytesPerSecond>0){info.append("  ·  ").append(formatTransferRate(row.bytesPerSecond));if(total>got)info.append("  ·  ").append(formatRemainingTime((long)((total-got)/row.bytesPerSecond)));}if(mime!=null&&!mime.isEmpty())info.append("\n").append(mime);if(modified>0)info.append("  ·  ").append(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new java.util.Date(modified)));long opened=prefs.getLong("download_opened_"+id,0L);if(opened>0)info.append("  ·  Opened ").append(java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(new java.util.Date(opened)));row.details.setText(info.toString());final int clickStatus=status;row.card.setOnClickListener(v->openDownloadedFile(id,title,mime,clickStatus));row.card.setAlpha(status==DownloadManager.STATUS_FAILED?0.82f:1f);
    }

    private void scheduleDownloadRefresh(Dialog dialog){downloadsRefreshTask=()->{if(dialog!=downloadsDialog||!dialog.isShowing())return;refreshDownloads(dialog);downloadsHandler.postDelayed(downloadsRefreshTask,850);};downloadsHandler.postDelayed(downloadsRefreshTask,850);}
    private String downloadReasonLabel(int reason){switch(reason){case DownloadManager.PAUSED_WAITING_FOR_NETWORK:return "waiting for network";case DownloadManager.PAUSED_WAITING_TO_RETRY:return "retrying";case DownloadManager.PAUSED_QUEUED_FOR_WIFI:return "waiting for Wi-Fi";case DownloadManager.PAUSED_UNKNOWN:return "paused";default:return "paused";}}
    private String downloadFailureLabel(int reason){switch(reason){case DownloadManager.ERROR_CANNOT_RESUME:return "Could not resume · tap to retry in browser";case DownloadManager.ERROR_DEVICE_NOT_FOUND:return "Storage unavailable";case DownloadManager.ERROR_FILE_ALREADY_EXISTS:return "File already exists";case DownloadManager.ERROR_FILE_ERROR:return "File or storage error";case DownloadManager.ERROR_HTTP_DATA_ERROR:return "Network data error";case DownloadManager.ERROR_INSUFFICIENT_SPACE:return "Not enough storage space";case DownloadManager.ERROR_TOO_MANY_REDIRECTS:return "Too many redirects";case DownloadManager.ERROR_UNHANDLED_HTTP_CODE:return "Server did not allow this download";case DownloadManager.ERROR_UNKNOWN:return "Download failed";default:return "Download failed ("+reason+")";}}
    private String formatTransferRate(double speed){if(speed<1024)return String.format(java.util.Locale.US,"%.0f B/s",speed);if(speed<1024*1024)return String.format(java.util.Locale.US,"%.0f KB/s",speed/1024);return String.format(java.util.Locale.US,"%.1f MB/s",speed/(1024*1024));}
    private String formatRemainingTime(long seconds){if(seconds<0)return "";if(seconds<60)return "~"+seconds+"s left";if(seconds<3600)return "~"+(seconds/60)+"m "+(seconds%60)+"s left";return "~"+(seconds/3600)+"h "+((seconds%3600)/60)+"m left";}
    private String downloadStatusLabel(int status){switch(status){case DownloadManager.STATUS_SUCCESSFUL:return "Complete · tap to preview";case DownloadManager.STATUS_FAILED:return "Failed";case DownloadManager.STATUS_RUNNING:return "Downloading";case DownloadManager.STATUS_PAUSED:return "Paused";case DownloadManager.STATUS_PENDING:return "Waiting";default:return "Download status";}}
    private String formatFileSize(long size){if(size<0)return "Size unknown";if(size<1024)return size+" B";if(size<1024*1024)return String.format(java.util.Locale.US,"%.1f KB",size/1024.0);if(size<1024L*1024L*1024L)return String.format(java.util.Locale.US,"%.1f MB",size/(1024.0*1024.0));return String.format(java.util.Locale.US,"%.2f GB",size/(1024.0*1024.0*1024.0));}
    private void openDownloadedFile(long id,String title,String mime,int status){
        if(status!=DownloadManager.STATUS_SUCCESSFUL){Toast.makeText(this,downloadStatusLabel(status),Toast.LENGTH_SHORT).show();return;}
        DownloadManager manager=(DownloadManager)getSystemService(DOWNLOAD_SERVICE);Uri uri=manager.getUriForDownloadedFile(id);if(uri==null){Toast.makeText(this,"Downloaded file is unavailable.",Toast.LENGTH_SHORT).show();return;}
        prefs.edit().putLong("download_opened_"+id,System.currentTimeMillis()).apply();
        String type=mime==null?"":mime.toLowerCase(java.util.Locale.ROOT);
        if(type.equals("application/octet-stream")||type.isEmpty()){String ext=android.webkit.MimeTypeMap.getFileExtensionFromUrl(title);String guess=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);if(guess!=null)type=guess;}
        if(type.startsWith("image/")||type.startsWith("audio/")||type.startsWith("video/")||type.equals("application/pdf")){
            Intent preview=new Intent(this,MediaPreviewActivity.class);preview.setData(uri);preview.putExtra(MediaPreviewActivity.EXTRA_URI,uri.toString());preview.putExtra(MediaPreviewActivity.EXTRA_MIME,type);preview.putExtra(MediaPreviewActivity.EXTRA_TITLE,title);preview.putExtra(MediaPreviewActivity.EXTRA_ACCENT,ACCENTS[themeIndex]);startActivity(preview);return;
        }
        try{Intent view=new Intent(Intent.ACTION_VIEW);view.setDataAndType(uri,type.isEmpty()?"*/*":type);view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(view,"Open downloaded file"));}catch(Exception e){Toast.makeText(this,"No app can open this file type.",Toast.LENGTH_SHORT).show();}
    }

    private void download(String url,String mime){if(url==null)return;try{DownloadManager.Request request=new DownloadManager.Request(Uri.parse(url));request.setTitle(requestTitle(url));request.setMimeType(mime);request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);request.setAllowedOverMetered(true);request.setAllowedOverRoaming(true);request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,"Mraprguild Browser/"+requestTitle(url));((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(request);Toast.makeText(this,"Download started",Toast.LENGTH_SHORT).show();}catch(Exception e){Toast.makeText(this,"Could not start download",Toast.LENGTH_SHORT).show();}}
    private String requestTitle(String url){String name=Uri.parse(url).getLastPathSegment();if(name==null||name.trim().isEmpty())name="download";name=name.replaceAll("[\\\\/:*?\"<>|]","_");return name.length()>140?name.substring(name.length()-140):name;}
    private void showAbout(){new AlertDialog.Builder(this).setTitle("Mraprguild Browser "+APP_VERSION).setMessage("Native Android browser powered by Mozilla GeckoView. Includes multi-tab browsing, visual templates, custom browser backgrounds, Gemini Web search, private browsing, Google Safe Browsing through a user-configured backend, tracker protection, DNS-over-HTTPS, download history with media and PDF previews, and desktop mode.").setPositiveButton("OK",null).show();}

    private void applyTheme(){
        if(root==null)return;int bg=darkMode?0xff111318:0xfff4f5f7;int panel=darkMode?0xff20232a:Color.WHITE;int text=darkMode?Color.WHITE:0xff202124;int soft=darkMode?0xff30343c:0xffe7e9ed;int accent=ACCENTS[themeIndex];
        root.setBackgroundColor(bg);top.setBackground(toolbarArtwork());bottom.setBackground(toolbarArtwork());address.setTextColor(text);address.setHintTextColor(darkMode?0xffb9bec8:0xff666a73);address.setHint(privateMode?"Private search or website":"Search or enter website");
        GradientDrawable addressShape=roundBackground(darkMode?0xff2a2d34:0xfff2f3f6,dp(22));addressShape.setStroke(dp(1),darkMode?0xff383c45:0xffe6e8ec);addressShell.setBackground(addressShape);
        top.getChildAt(0).setBackgroundColor(Color.TRANSPARENT);
        privateBadge.setVisibility(privateMode?View.VISIBLE:View.GONE);privateBadge.setBackgroundColor(soft);privateBadge.setTextColor(accent);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
        for(int i=0;i<bottom.getChildCount();i++)if(bottom.getChildAt(i) instanceof Button)((Button)bottom.getChildAt(i)).setTextColor(text);
        if(startPageRoot!=null){boolean show=startPageView.getVisibility()==View.VISIBLE;renderStartPage();startPageView.setVisibility(show?View.VISIBLE:View.GONE);if(show)startPageView.bringToFront();}
        getWindow().setStatusBarColor(panel);getWindow().setNavigationBarColor(bg);getWindow().getDecorView().setSystemUiVisibility(darkMode?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }
    private Button smallButton(String label){
        Button b=new Button(this);b.setText(label);b.setTextSize(22);b.setGravity(Gravity.CENTER);b.setPadding(0,0,0,0);b.setMinWidth(0);b.setMinimumWidth(0);b.setAllCaps(false);b.setTextColor(darkMode?Color.WHITE:0xff202124);b.setElevation(0);b.setStateListAnimator(null);
        android.graphics.drawable.GradientDrawable mask=roundBackground(Color.WHITE,dp(28));int ripple=darkMode?0x33ffffff:0x22000000;b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(ripple),null,mask));return b;
    }
    private Button actionButton(String title,Runnable action){Button b=smallButton(title);b.setTextSize(title.equals("⌂")?24:26);b.setContentDescription(title.equals("‹")?"Go back":title.equals("›")?"Go forward":title.equals("⌂")?"Home":"Reload page");b.setOnClickListener(v->action.run());return b;}
    private LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,dp(52),1);}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}

    @Override protected void onResume(){
        super.onResume();activityResumed=true;
        boolean canInstall=Build.VERSION.SDK_INT<26||getPackageManager().canRequestPackageInstalls();
        if(prefs.getBoolean("update_install_permission_pending",false)){
            String version=prefs.getString("update_install_version","");
            prefs.edit().remove("update_install_permission_pending").apply();
            if(canInstall){long id=prefs.getLong("update_download_id",-1L);if(id!=-1L)handleUpdateDownload(id);else if(!version.isEmpty())enqueueUpdateDownload(version);}
            else{prefs.edit().remove("update_prompted_"+version).apply();Toast.makeText(this,"Allow installs for Mraprguild Browser in Android settings to continue.",Toast.LENGTH_LONG).show();}
        }
        if(canInstall){long id=prefs.getLong("update_download_id",-1L);if(id!=-1L)handleUpdateDownload(id);}
        if(!pendingUpdateVersion.isEmpty()&&!updateDialogShown){String version=pendingUpdateVersion,notes=pendingUpdateNotes;presentUpdateDialog(version,notes);}
    }
    @Override protected void onPause(){activityResumed=false;super.onPause();}

    @Override public void onConfigurationChanged(Configuration configuration){
        super.onConfigurationChanged(configuration);boolean systemDark=(configuration.uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        if(darkMode!=systemDark){darkMode=systemDark;applyTheme();refreshSettingsIfVisible();}
        if(videoFullscreen&&fullscreenLayer!=null)fullscreenLayer.post(this::resizeFullscreenSliders);
    }
    @Override public void onBackPressed(){if(videoFullscreen){exitVideoFullscreen(true);return;}if(session!=null&&canBack)navigateBack();else super.onBackPressed();}
    @Override public Object onRetainNonConfigurationInstance(){return privateMode?null:currentUrl();}
    @Override protected void onDestroy(){if(updateReceiverRegistered&&updateDownloadReceiver!=null){try{unregisterReceiver(updateDownloadReceiver);}catch(Exception ignored){}updateReceiverRegistered=false;}if(pendingAndroidPermission!=null){pendingAndroidPermission.reject();pendingAndroidPermission=null;}closeAllBrowserTabs();if(runtime!=null)runtime.shutdown();super.onDestroy();}
}
