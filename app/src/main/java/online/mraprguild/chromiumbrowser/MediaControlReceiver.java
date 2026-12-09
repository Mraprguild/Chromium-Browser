package online.mraprguild.chromiumbrowser;
import android.content.BroadcastReceiver;import android.content.Context;import android.content.Intent;
public class MediaControlReceiver extends BroadcastReceiver{@Override public void onReceive(Context context,Intent intent){if(intent!=null)MainActivity.dispatchMediaControl(intent.getAction());}}