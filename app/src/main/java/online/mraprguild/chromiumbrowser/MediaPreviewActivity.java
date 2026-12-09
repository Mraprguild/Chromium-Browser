package online.mraprguild.chromiumbrowser;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.pdf.PdfRenderer;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.io.InputStream;
import java.util.Locale;

public class MediaPreviewActivity extends Activity {
    public static final String EXTRA_URI="preview_uri", EXTRA_MIME="preview_mime", EXTRA_TITLE="preview_title", EXTRA_ACCENT="preview_accent";
    private Uri uri;
    private String mime, title;
    private int accent;
    private MediaPlayer player;
    private SeekBar seek, volume;
    private TextView timeLabel, playButton, speedButton, repeatButton;
    private boolean dragging, repeat, audioFocus;
    private float speed=1f;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private ImageView imageView;
    private Matrix imageMatrix;
    private float imageScale=1f;
    private PdfRenderer pdfRenderer;
    private PdfRenderer.Page pdfPage;
    private ParcelFileDescriptor pdfDescriptor;
    private int pdfPageIndex;
    private TextView pdfCounter;
    private ImageView pdfImage;
    private final AudioManager.OnAudioFocusChangeListener focusListener=change->{
        if(change<=AudioManager.AUDIOFOCUS_LOSS_TRANSIENT){if(player!=null&&player.isPlaying()){player.pause();setPlayIcon(false);}}
        else if(change==AudioManager.AUDIOFOCUS_GAIN&&player!=null){player.setVolume(volume==null?1f:volume.getProgress()/100f,volume==null?1f:volume.getProgress()/100f);}
    };
    private final Runnable progressTask=()->updateProgress();

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        String value=getIntent().getStringExtra(EXTRA_URI);uri=Uri.parse(value==null?"":value);mime=getIntent().getStringExtra(EXTRA_MIME);title=getIntent().getStringExtra(EXTRA_TITLE);accent=getIntent().getIntExtra(EXTRA_ACCENT,0xffe53935);if(title==null)title="Downloaded media";
        getWindow().setStatusBarColor(0xff111318);getWindow().setNavigationBarColor(0xff111318);
        String type=mime==null?"":mime.toLowerCase(Locale.ROOT);
        if(type.startsWith("video/"))showVideo();else if(type.startsWith("image/"))showImage();else if(type.equals("application/pdf")||title.toLowerCase(Locale.ROOT).endsWith(".pdf"))showPdf();else showAudio();
    }
    private LinearLayout base(String subtitle){
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setGravity(Gravity.CENTER);root.setPadding(dp(18),dp(12),dp(18),dp(12));root.setBackgroundColor(0xff111318);
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);Button back=new Button(this);back.setText("‹");back.setTextSize(30);back.setTextColor(Color.WHITE);back.setBackgroundColor(Color.TRANSPARENT);back.setOnClickListener(v->finish());bar.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);TextView titleView=new TextView(this);titleView.setText(title);titleView.setTextSize(16);titleView.setTypeface(null,1);titleView.setTextColor(Color.WHITE);titleView.setMaxLines(1);titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);labels.addView(titleView);TextView sub=new TextView(this);sub.setText(subtitle);sub.setTextSize(12);sub.setTextColor(0xffaeb6c2);labels.addView(sub);bar.addView(labels,new LinearLayout.LayoutParams(0,-2,1));root.addView(bar,new LinearLayout.LayoutParams(-1,dp(58)));return root;
    }
    private void showVideo(){
        LinearLayout root=base("Video · Mraprguild Browser");FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Color.BLACK);android.widget.VideoView video=new android.widget.VideoView(this);frame.addView(video,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));android.widget.MediaController controller=new android.widget.MediaController(this);controller.setAnchorView(video);video.setMediaController(controller);video.setVideoURI(uri);video.setOnPreparedListener(mp->{mp.setLooping(false);video.start();});video.setOnErrorListener((mp,what,extra)->{Toast.makeText(this,"This video format could not be played on this device.",Toast.LENGTH_LONG).show();return true;});root.addView(frame,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
    }
    private void showImage(){
        LinearLayout root=base("Image · zoom, rotate and share");imageView=new ImageView(this);imageView.setScaleType(ImageView.ScaleType.MATRIX);imageView.setBackgroundColor(Color.BLACK);root.addView(imageView,new LinearLayout.LayoutParams(-1,0,1));LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);controls.addView(control("−",()->zoomImage(.8f)),equal());controls.addView(control("Reset",()->resetImage()),equal());controls.addView(control("+",()->zoomImage(1.25f)),equal());controls.addView(control("↻",()->rotateImage()),equal());controls.addView(control("Share",()->shareFile()),equal());root.addView(controls,new LinearLayout.LayoutParams(-1,dp(52)));setContentView(root);
        new Thread(()->{Bitmap bitmap=decodeImage();runOnUiThread(()->{if(bitmap!=null){imageView.setImageBitmap(bitmap);imageView.post(this::resetImage);}else Toast.makeText(this,"Could not preview this image.",Toast.LENGTH_LONG).show();});},"download-image-preview").start();
    }
    private Bitmap decodeImage(){try(InputStream first=getContentResolver().openInputStream(uri)){if(first==null)return null;BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeStream(first,null,bounds);int max=Math.max(getResources().getDisplayMetrics().widthPixels,getResources().getDisplayMetrics().heightPixels);int sample=1;while(bounds.outWidth/sample>max*2||bounds.outHeight/sample>max*2)sample*=2;try(InputStream second=getContentResolver().openInputStream(uri)){BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=sample;return BitmapFactory.decodeStream(second,null,opts);}}catch(Exception e){return null;}}
    private void resetImage(){if(imageView==null||imageView.getDrawable()==null)return;float iw=imageView.getDrawable().getIntrinsicWidth(),ih=imageView.getDrawable().getIntrinsicHeight();if(iw<=0||ih<=0)return;float fit=Math.min(imageView.getWidth()/iw,imageView.getHeight()/ih);imageScale=fit;imageMatrix=new Matrix();imageMatrix.setScale(fit,fit);imageMatrix.postTranslate((imageView.getWidth()-iw*fit)/2f,(imageView.getHeight()-ih*fit)/2f);imageView.setImageMatrix(imageMatrix);}
    private void zoomImage(float factor){if(imageMatrix==null)return;imageScale=Math.max(.35f,Math.min(5f,imageScale*factor));imageMatrix.postScale(factor,factor,imageView.getWidth()/2f,imageView.getHeight()/2f);imageView.setImageMatrix(imageMatrix);}
    private void rotateImage(){if(imageMatrix==null)return;imageMatrix.postRotate(90,imageView.getWidth()/2f,imageView.getHeight()/2f);imageView.setImageMatrix(imageMatrix);}
    private void showPdf(){
        LinearLayout root=base("PDF · page controls");FrameLayout pageFrame=new FrameLayout(this);pageFrame.setBackgroundColor(0xff252932);ImageView pageImage=new ImageView(this);pageImage.setScaleType(ImageView.ScaleType.FIT_CENTER);pdfImage=pageImage;pageFrame.addView(pageImage,new FrameLayout.LayoutParams(-1,-1));root.addView(pageFrame,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);Button previous=control("‹",()->renderPdfPage(-1));controls.addView(previous,equal());pdfCounter=new TextView(this);pdfCounter.setTextColor(Color.WHITE);pdfCounter.setGravity(Gravity.CENTER);controls.addView(pdfCounter,equal());controls.addView(control("›",()->renderPdfPage(1)),equal());controls.addView(control("Share",()->shareFile()),equal());root.addView(controls,new LinearLayout.LayoutParams(-1,dp(52)));setContentView(root);
        try{pdfDescriptor=getContentResolver().openFileDescriptor(uri,"r");if(pdfDescriptor==null)throw new IllegalStateException("File unavailable");pdfRenderer=new PdfRenderer(pdfDescriptor);renderPdfPage(0);}catch(Exception e){Toast.makeText(this,"Could not open this PDF on this device.",Toast.LENGTH_LONG).show();}
    }
    private void renderPdfPage(int step){
        if(pdfRenderer==null)return;pdfPageIndex=Math.max(0,Math.min(pdfRenderer.getPageCount()-1,pdfPageIndex+step));if(pdfPage!=null){pdfPage.close();pdfPage=null;}pdfPage=pdfRenderer.openPage(pdfPageIndex);
        int width=Math.max(1,getResources().getDisplayMetrics().widthPixels-dp(32));int height=Math.max(1,(int)(width*(pdfPage.getHeight()/(float)Math.max(1,pdfPage.getWidth()))));Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);pdfPage.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);if(pdfImage!=null)pdfImage.setImageBitmap(bitmap);if(pdfCounter!=null)pdfCounter.setText((pdfPageIndex+1)+" / "+pdfRenderer.getPageCount());
    }
    private void showAudio(){
        LinearLayout root=base("Music player · seek, speed, repeat and volume");View spacer=new View(this);root.addView(spacer,new LinearLayout.LayoutParams(-1,0,1));TextView art=new TextView(this);art.setText("♫");art.setTextSize(76);art.setTextColor(accent);art.setGravity(Gravity.CENTER);art.setBackground(roundShape(0xff1b1e25,dp(32)));LinearLayout.LayoutParams artLp=new LinearLayout.LayoutParams(dp(150),dp(150));artLp.bottomMargin=dp(18);root.addView(art,artLp);
        TextView name=new TextView(this);name.setText(title);name.setTextColor(Color.WHITE);name.setTextSize(18);name.setGravity(Gravity.CENTER);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);root.addView(name,new LinearLayout.LayoutParams(-1,-2));
        seek=new SeekBar(this);seek.setMax(1000);seek.setEnabled(false);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));root.addView(seek,new LinearLayout.LayoutParams(-1,dp(42)));timeLabel=new TextView(this);timeLabel.setText("Preparing audio…");timeLabel.setTextColor(0xffb5bbc6);timeLabel.setGravity(Gravity.CENTER);root.addView(timeLabel,new LinearLayout.LayoutParams(-1,dp(24)));
        LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);controls.addView(control("−10",()->skip(-10000)),equal());playButton=control("▶",()->togglePlayback());playButton.setTextSize(23);playButton.setTextColor(Color.WHITE);playButton.setBackground(roundShape(accent,dp(40)));controls.addView(playButton,equal());controls.addView(control("+30",()->skip(30000)),equal());root.addView(controls,new LinearLayout.LayoutParams(-1,dp(62)));
        LinearLayout options=new LinearLayout(this);options.setGravity(Gravity.CENTER);speedButton=control("1.0×",()->cycleSpeed());options.addView(speedButton,equal());repeatButton=control("Repeat off",()->{repeat=!repeat;repeatButton.setText(repeat?"Repeat on":"Repeat off");});options.addView(repeatButton,equal());root.addView(options,new LinearLayout.LayoutParams(-1,dp(48)));
        TextView volumeLabel=new TextView(this);volumeLabel.setText("Volume");volumeLabel.setTextColor(0xffb5bbc6);volumeLabel.setTextSize(12);root.addView(volumeLabel);volume=new SeekBar(this);volume.setMax(100);volume.setProgress(80);volume.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));root.addView(volume,new LinearLayout.LayoutParams(-1,dp(36)));root.addView(new View(this),new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){if(user&&player!=null&&player.getDuration()>0)timeLabel.setText(clock(p)+" / "+clock(player.getDuration()));}public void onStartTrackingTouch(SeekBar b){dragging=true;}public void onStopTrackingTouch(SeekBar b){dragging=false;if(player!=null)player.seekTo(b.getProgress());}});
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean user){if(player!=null)player.setVolume(p/100f,p/100f);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        try{player=new MediaPlayer();player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());player.setDataSource(this,uri);player.setOnPreparedListener(mp->{seek.setEnabled(true);seek.setMax(mp.getDuration());timeLabel.setText(clock(0)+" / "+clock(mp.getDuration()));mp.setVolume(volume.getProgress()/100f,volume.getProgress()/100f);});player.setOnCompletionListener(mp->{if(repeat){mp.seekTo(0);mp.start();setPlayIcon(true);}else{setPlayIcon(false);seek.setProgress(0);}});player.setOnErrorListener((mp,what,extra)->{Toast.makeText(this,"This audio format could not be played on this device.",Toast.LENGTH_LONG).show();return true;});player.prepareAsync();}catch(Exception e){Toast.makeText(this,"Could not load this audio file.",Toast.LENGTH_LONG).show();}handler.post(progressTask);
    }
    private void updateProgress(){if(player!=null&&player.isPlaying()&&!dragging){seek.setProgress(player.getCurrentPosition());timeLabel.setText(clock(player.getCurrentPosition())+" / "+clock(player.getDuration()));}handler.postDelayed(progressTask,500);}
    private void togglePlayback(){if(player==null)return;AudioManager manager=(AudioManager)getSystemService(AUDIO_SERVICE);if(!player.isPlaying()){int result=manager.requestAudioFocus(focusListener,AudioManager.STREAM_MUSIC,AudioManager.AUDIOFOCUS_GAIN);audioFocus=result==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;if(audioFocus){player.start();setPlayIcon(true);}}else{player.pause();setPlayIcon(false);}}
    private void setPlayIcon(boolean playing){if(playButton!=null)playButton.setText(playing?"Ⅱ":"▶");}
    private void skip(int ms){if(player!=null){int pos=Math.max(0,Math.min(player.getDuration(),player.getCurrentPosition()+ms));player.seekTo(pos);seek.setProgress(pos);}}
    private void cycleSpeed(){float[] values={0.75f,1f,1.25f,1.5f,2f};int next=0;for(int i=0;i<values.length;i++)if(values[i]==speed)next=(i+1)%values.length;speed=values[next];speedButton.setText(String.format(Locale.US,"%.2f×",speed));if(player!=null&&android.os.Build.VERSION.SDK_INT>=23){try{player.setPlaybackParams(player.getPlaybackParams().setSpeed(speed));}catch(Exception ignored){}}}
    private void shareFile(){try{Intent share=new Intent(Intent.ACTION_SEND);share.setType(mime==null?"*/*":mime);share.putExtra(Intent.EXTRA_STREAM,uri);share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(share,"Share file"));}catch(Exception ignored){}}
    private Button control(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(Color.WHITE);b.setBackground(roundShape(0xff252932,dp(18)));b.setOnClickListener(v->action.run());return b;}
    private LinearLayout.LayoutParams equal(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(3),0,dp(3),0);return p;}
    private android.graphics.drawable.GradientDrawable roundShape(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private String clock(int ms){int seconds=Math.max(0,ms/1000);return String.format(Locale.US,"%02d:%02d",seconds/60,seconds%60);}
    private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    @Override protected void onDestroy(){handler.removeCallbacks(progressTask);if(player!=null){try{player.stop();}catch(Exception ignored){}player.release();player=null;}if(audioFocus){((AudioManager)getSystemService(AUDIO_SERVICE)).abandonAudioFocus(focusListener);audioFocus=false;}if(pdfPage!=null)pdfPage.close();if(pdfRenderer!=null)pdfRenderer.close();if(pdfDescriptor!=null)try{pdfDescriptor.close();}catch(Exception ignored){}super.onDestroy();}
}
