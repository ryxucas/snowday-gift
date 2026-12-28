package fun.snowday.universal;
import android.app.Activity;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import java.io.*;
public final class Gift extends Activity {
    private WebView page;
    private SnowAudio audio;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(0xfffaf8f2);
        getWindow().setNavigationBarColor(0xfffaf8f2);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        page=new WebView(this);
        audio=new SnowAudio(page);
        page.addJavascriptInterface(audio,"SnowAudio");
        page.setBackgroundColor(0xfffaf8f2);
        page.setOverScrollMode(View.OVER_SCROLL_NEVER);
        android.widget.FrameLayout root=new android.widget.FrameLayout(this);
        root.setBackgroundColor(0xfffaf8f2);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){
          public WindowInsets onApplyWindowInsets(View v, WindowInsets i){
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i.consumeSystemWindowInsets();
          }
        });
        root.addView(page);setContentView(root);
        WebSettings s=page.getSettings();
        s.setJavaScriptEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);s.setMediaPlaybackRequiresUserGesture(false);
        page.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r){return true;}
        });
        try(InputStream in=getAssets().open("index.html");ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n);
            page.loadDataWithBaseURL("https://gift.invalid/",out.toString("UTF-8"),"text/html","UTF-8",null);
        }catch(IOException error){throw new IllegalStateException(error);}
    }
    @Override public void onBackPressed(){
        page.evaluateJavascript("(function(){var dlg=document.getElementById('again');if(dlg.open){dlg.close();return true;}if(document.getElementById('letterLayer').hidden)return false;document.getElementById('closeLetter').click();return true})()",new ValueCallback<String>(){public void onReceiveValue(String result){if(!"true".equals(result))finish();}});
    }
    @Override protected void onPause(){audio.pause();page.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();page.onResume();audio.resume();}
    @Override protected void onDestroy(){audio.destroy();page.removeJavascriptInterface("SnowAudio");page.destroy();super.onDestroy();}
}
