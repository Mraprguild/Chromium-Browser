package online.mraprguild.chromiumbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Gemini Search grounded with Google Search and streamed into the app as it is generated. */
public class GeminiSearchActivity extends Activity {
    static final String EXTRA_QUERY="gemini_query";
    private EditText question;
    private TextView answer,status;
    private ProgressBar spinner;
    private Button search;
    private volatile HttpURLConnection activeConnection;
    private volatile boolean destroyed;
    private final Map<String,String> citations=new LinkedHashMap<>();

    @Override protected void onCreate(Bundle state){super.onCreate(state);getWindow().setStatusBarColor(0xff111318);getWindow().setNavigationBarColor(0xff111318);buildUi();String initial=getIntent().getStringExtra(EXTRA_QUERY);if(initial!=null){question.setText(initial);runSearch();}}
    private void buildUi(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(12),dp(18),dp(12));root.setBackgroundColor(0xff111318);
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);Button back=button("‹");back.setTextSize(28);back.setOnClickListener(v->finish());header.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));TextView title=new TextView(this);title.setText("Gemini AI Search");title.setTextSize(20);title.setTypeface(null,1);title.setTextColor(Color.WHITE);header.addView(title);root.addView(header);
        TextView subtitle=new TextView(this);subtitle.setText("Live web search with Gemini · answers stream as they are generated");subtitle.setTextSize(12);subtitle.setTextColor(0xffb6bdc8);subtitle.setPadding(0,dp(4),0,dp(10));root.addView(subtitle);
        question=new EditText(this);question.setTextColor(Color.WHITE);question.setHintTextColor(0xffaeb6c2);question.setHint("Ask about a topic or current event");question.setMinLines(2);question.setMaxLines(4);question.setGravity(Gravity.TOP|Gravity.START);question.setPadding(dp(12),dp(10),dp(12),dp(10));question.setBackground(round(0xff20232a,dp(16)));question.setImeOptions(EditorInfo.IME_ACTION_SEARCH);question.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_SEARCH){runSearch();return true;}return false;});root.addView(question,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);search=button("Search with Gemini");search.setTextColor(Color.WHITE);search.setBackground(round(0xffc62828,dp(18)));search.setOnClickListener(v->runSearch());row.addView(search,new LinearLayout.LayoutParams(0,dp(48),1));spinner=new ProgressBar(this);spinner.setIndeterminate(true);spinner.setVisibility(android.view.View.GONE);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(28),dp(28));sp.leftMargin=dp(12);row.addView(spinner,sp);root.addView(row,new LinearLayout.LayoutParams(-1,-2));
        status=new TextView(this);status.setText(GeminiKeyStore.hasKey(this)?"Search with your own Gemini API key.":"Add your Gemini API key to enable AI search. It is encrypted on this device.");status.setTextSize(12);status.setTextColor(0xffb6bdc8);status.setPadding(dp(2),dp(10),dp(2),dp(8));root.addView(status);
        Button keyButton=button(GeminiKeyStore.hasKey(this)?"Manage Gemini API key":"Set up Gemini API key");keyButton.setOnClickListener(v->manageApiKey());root.addView(keyButton,new LinearLayout.LayoutParams(-1,dp(44)));
        ScrollView scroll=new ScrollView(this);answer=new TextView(this);answer.setTextColor(0xfff0f1f4);answer.setTextSize(15);answer.setTextIsSelectable(true);answer.setAutoLinkMask(Linkify.WEB_URLS);answer.setMovementMethod(LinkMovementMethod.getInstance());answer.setPadding(dp(14),dp(14),dp(14),dp(18));answer.setBackground(round(0xff1a1d23,dp(18)));scroll.addView(answer);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        Button google=button("Open Google results");google.setOnClickListener(v->{String q=question.getText().toString().trim();if(!q.isEmpty())try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/search?q="+URLEncoder.encode(q,"UTF-8"))));}catch(Exception ignored){}});root.addView(google,new LinearLayout.LayoutParams(-1,dp(46)));
        setContentView(root);
    }
    private void runSearch(){
        String q=question.getText().toString().trim();if(q.isEmpty()){question.setError("Enter a question");return;}String key=GeminiKeyStore.load(this);if(key==null||key.isEmpty()){status.setText("Set up your Gemini API key below, then try again.");return;}
        if(activeConnection!=null){activeConnection.disconnect();activeConnection=null;}
        citations.clear();answer.setText("");status.setText("Connecting to Gemini…");spinner.setVisibility(android.view.View.VISIBLE);search.setEnabled(false);
        new Thread(()->streamSearch(q,key),"gemini-live-search").start();
    }
    private void streamSearch(String query,String key){
        HttpURLConnection connection=null;String failure=null;boolean received=false;
        try{
            connection=(HttpURLConnection)new URL("https://generativelanguage.googleapis.com/v1beta/interactions").openConnection();activeConnection=connection;connection.setRequestMethod("POST");connection.setConnectTimeout(15000);connection.setReadTimeout(90000);connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json; charset=utf-8");connection.setRequestProperty("Accept","text/event-stream");connection.setRequestProperty("x-goog-api-key",key);
            JSONObject body=new JSONObject();body.put("model","gemini-3.8-flash");body.put("input",query);body.put("stream",true);org.json.JSONArray tools=new org.json.JSONArray();tools.put(new JSONObject().put("type","google_search"));body.put("tools",tools);
            try(OutputStream out=connection.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            int code=connection.getResponseCode();if(code<200||code>=300){String error="Gemini request failed (HTTP "+code+"). Check the API key, quota, and network.";try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getErrorStream(),StandardCharsets.UTF_8))){String line;StringBuilder bodyError=new StringBuilder();while((line=reader.readLine())!=null)bodyError.append(line);JSONObject json=new JSONObject(bodyError.toString());JSONObject err=json.optJSONObject("error");if(err!=null)error=err.optString("message",error);}catch(Exception ignored){}throw new IllegalStateException(error);}
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream(),StandardCharsets.UTF_8))){String line;StringBuilder data=new StringBuilder();while(!destroyed&&(line=reader.readLine())!=null){if(line.startsWith("data:")){if(data.length()>0)data.append('\n');data.append(line.substring(5).trim());continue;}if(line.isEmpty()&&data.length()>0){String chunk=data.toString();data.setLength(0);if("[DONE]".equals(chunk))break;JSONObject event;try{event=new JSONObject(chunk);}catch(Exception ignored){continue;}String eventType=event.optString("event_type","");if("error".equals(eventType)){JSONObject apiError=event.optJSONObject("error");throw new IllegalStateException(apiError==null?"Gemini Search returned a streaming error.":apiError.optString("message","Gemini Search returned a streaming error."));}if(eventType.contains("search_call"))publishStatus("Searching the live web…");else if(eventType.contains("search_result"))publishStatus("Reading search results and citations…");else if(eventType.equals("interaction.completed"))publishStatus("Answer complete · web search enabled");JSONObject delta=event.optJSONObject("delta");if(delta!=null&&("text".equals(delta.optString("type","text"))||delta.has("text"))){String piece=delta.optString("text","");if(piece.isEmpty()){JSONObject content=delta.optJSONObject("content");if(content!=null)piece=content.optString("text","");}if(!piece.isEmpty()){received=true;publishText(piece);}}collectCitations(event);}}}
            if(!citations.isEmpty()){StringBuilder sourceText=new StringBuilder("\n\nSources\n");for(Map.Entry<String,String> item:citations.entrySet())sourceText.append("• ").append(item.getKey()).append("\n").append(item.getValue()).append("\n");publishText(sourceText.toString());}
            if(!received)publishStatus("Gemini finished without a text answer. Try a shorter question.");
        }catch(Exception e){failure=e.getMessage()==null?"Could not reach Gemini Search.":e.getMessage();}
        finally{if(connection!=null)connection.disconnect();activeConnection=null;String message=failure;runOnUiThread(()->{spinner.setVisibility(android.view.View.GONE);search.setEnabled(true);if(message!=null)status.setText(message);});}
    }
    private void publishText(String text){runOnUiThread(()->{if(destroyed)return;answer.append(text);});}
    private void publishStatus(String text){runOnUiThread(()->{if(!destroyed)status.setText(text);});}
    private void collectCitations(JSONObject object){if(object==null)return;String type=object.optString("type","");if(type.equals("url_citation")){String url=object.optString("url",object.optString("uri",""));if(url.startsWith("https://"))citations.put(object.optString("title",Uri.parse(url).getHost()),url);}java.util.Iterator<String> keys=object.keys();while(keys.hasNext()){String key=keys.next();Object value=object.opt(key);if(value instanceof JSONObject)collectCitations((JSONObject)value);else if(value instanceof org.json.JSONArray){org.json.JSONArray array=(org.json.JSONArray)value;for(int i=0;i<array.length();i++){JSONObject item=array.optJSONObject(i);if(item!=null)collectCitations(item);}}}}
    private Button button(String label){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(Color.WHITE);b.setBackground(round(0xff252932,dp(16)));return b;}
    private void manageApiKey(){
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Paste your Google AI Studio API key");input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setTextColor(Color.WHITE);input.setHintTextColor(0xffaeb6c2);input.setPadding(dp(12),dp(10),dp(12),dp(10));input.setBackground(round(0xff20232a,dp(12)));
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(20),dp(8),dp(20),dp(4));TextView help=new TextView(this);help.setText("Create your own API key in Google AI Studio. It is encrypted on this phone and sent to Google only when you run Gemini Search. Google may apply quotas or charges.");help.setTextColor(0xffb6bdc8);help.setTextSize(13);help.setPadding(0,0,0,dp(10));box.addView(help);box.addView(input);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Gemini API key").setView(box).setNegativeButton("Cancel",null).setPositiveButton("Save securely",(d,w)->{String value=input.getText().toString().trim();if(value.isEmpty()){status.setText("Enter an API key from Google AI Studio.");return;}try{GeminiKeyStore.save(this,value);status.setText("Gemini API key encrypted on this device. Try your search again.");Toast.makeText(this,"Gemini key saved securely",Toast.LENGTH_SHORT).show();}catch(Exception e){status.setText("Could not securely save the Gemini API key.");}});
        dialog.setNeutralButton(GeminiKeyStore.hasKey(this)?"Remove key":"Get API key",(d,w)->{if(GeminiKeyStore.hasKey(this)){GeminiKeyStore.clear(this);status.setText("Gemini API key removed from this device.");}else try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://aistudio.google.com/app/apikey")));}catch(Exception ignored){}});
        dialog.show();
    }
    private android.graphics.drawable.GradientDrawable round(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private int dp(int value){return (int)(value*getResources().getDisplayMetrics().density+0.5f);}
    @Override protected void onDestroy(){destroyed=true;if(activeConnection!=null)activeConnection.disconnect();super.onDestroy();}
}
