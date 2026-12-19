package io.github.khacollab.stairs;
import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.webkit.*;
import android.widget.Toast;
import java.util.Locale;
public class MainActivity extends Activity {
    TextToSpeech speech;
    boolean ready;
    WebView web;
    public class Voice {
        @JavascriptInterface public void say(boolean en, boolean up) {
            runOnUiThread(() -> {
                if(!ready || speech.setLanguage(en ? Locale.US : Locale.TAIWAN)<0){
                    Toast.makeText(MainActivity.this,en?"Voice unavailable":"無法使用語音",Toast.LENGTH_SHORT).show();
                    return;
                }
                speech.speak(en?(up?"Walking upstairs":"Walking downstairs"):(up?"正在上樓梯":"正在下樓梯"),TextToSpeech.QUEUE_FLUSH,null,"trial");
            });
        }
    }
    public void onCreate(Bundle state) {
        super.onCreate(state);
        speech=new TextToSpeech(this,status -> ready=status==TextToSpeech.SUCCESS);
        web=new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){return true;}
        });
        web.addJavascriptInterface(new Voice(),"StairVoice");
        setContentView(web);
        web.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        web.loadUrl("file:///android_asset/index.html");
    }
    protected void onPause(){if(speech!=null)speech.stop();super.onPause();}
    protected void onDestroy(){ready=false;if(speech!=null)speech.shutdown();web.destroy();super.onDestroy();}
}
