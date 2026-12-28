package fun.snowday.universal;
import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.*;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import java.util.HashMap;
import java.util.HashSet;

/** Only two commands are available to the bundled, offline page. All state is main-thread confined. */
public final class SnowAudio implements AudioManager.OnAudioFocusChangeListener {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final WebView page;
    private final AssetManager assets;
    private final AudioManager manager;
    private final AudioAttributes attrs=new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    private final AudioFocusRequest request;
    private final HashMap<String,Integer> clips=new HashMap<>();
    private final HashSet<Integer> ready=new HashSet<>();
    private SoundPool fx;
    private final MediaPlayer[] tracks=new MediaPlayer[3];
    private final boolean[] prepared=new boolean[3], playing=new boolean[3];
    private final float[] gain=new float[3];
    private final float[] level={0,.32f,.345f};
    private boolean resumed,focus,failed,destroyed,duck,transientLoss;
    private int wanted,whirl,status=-2;
    private float whirlLevel;
    private boolean holding;
    SnowAudio(WebView view){
        page=view;assets=view.getContext().getAssets();
        manager=(AudioManager)view.getContext().getSystemService(Context.AUDIO_SERVICE);
        request=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
          .setAudioAttributes(attrs).setOnAudioFocusChangeListener(this,ui).build();
    }
    private void report(int value){
        if(destroyed||status==value)return;
        status=value;
        page.evaluateJavascript("window.__snowAudioStatus && window.__snowAudioStatus("+value+")",null);
    }
    private boolean audible(){return !failed&&!destroyed&&resumed&&focus&&wanted!=0;}
    private void init() throws Exception {
        fx=new SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attrs).build();
        fx.setOnLoadCompleteListener(new SoundPool.OnLoadCompleteListener(){
            @Override public void onLoadComplete(SoundPool p,int id,int result){
                if(destroyed||failed)return;
                if(result!=0){fallback();return;}
                ready.add(id);
            }
        });
        for(String file:assets.list("audio")){
            if(!file.endsWith(".wav"))continue;
            try(AssetFileDescriptor fd=assets.openFd("audio/"+file)){
                int id=fx.load(fd,1);
                if(id==0)throw new java.io.IOException("effect");
                clips.put(file.substring(0,file.length()-4),id);
            }
        }
        for(int i=1;i<=2;i++){
            final int n=i;
            final MediaPlayer mp=tracks[i]=new MediaPlayer();
            mp.setAudioAttributes(attrs);
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener(){
                @Override public boolean onError(MediaPlayer p,int what,int extra){fallback();return true;}
            });
            mp.setOnPreparedListener(new MediaPlayer.OnPreparedListener(){
                @Override public void onPrepared(MediaPlayer p){
                    if(destroyed||failed)return;
                    try{p.setLooping(true);p.setVolume(0,0);prepared[n]=true;sync();}
                    catch(RuntimeException error){fallback();}
                }
            });
            try(AssetFileDescriptor fd=assets.openFd(i==1?"audio/square.ogg":"audio/mail.ogg")){
                mp.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
            }
            mp.prepareAsync();
        }
        ui.postDelayed(new Runnable(){public void run(){
            if(!destroyed&&!failed&&(!prepared[1]||!prepared[2]||ready.size()<clips.size()))fallback();
        }},8000);
    }
    @JavascriptInterface public void music(final int choice){
        if(choice<0||choice>2)return;
        ui.post(new Runnable(){public void run(){
            if(destroyed)return;
            if(failed){status=-2;report(-1);return;}
            int old=wanted;wanted=choice;
            if(old!=choice&&choice==2&&prepared[2]){
                try{tracks[2].setVolume(0,0);gain[2]=0;tracks[2].seekTo(0);}
                catch(RuntimeException error){fallback();return;}
            }
            if(choice!=1){holding=false;if(fx!=null)fx.autoPause();}
            if(choice==0){stopWhirl();abandon();}
            sync();
        }});
    }
    @JavascriptInterface public void sound(final String name){
        if(name==null||name.length()>16)return;
        ui.post(new Runnable(){public void run(){
            if(!audible()||fx==null||wanted!=1)return;
            if("stopSwirl".equals(name)){holding=false;startFade();return;}
            Integer id=clips.get(name);
            if(id==null||!ready.contains(id))return;
            if("swirl".equals(name)){
                holding=true;
                if(whirl==0){whirlLevel=0;whirl=fx.play(id,0,0,2,-1,1);}
                startFade();
            }else{
                float volume=duck?.24f:1f;
                fx.play(id,volume,volume,1,0,1);
            }
        }});
    }
    private void sync(){
        if(destroyed||failed)return;
        if(!resumed||wanted==0||transientLoss){quiet();return;}
        try{
            if(!focus){
                focus=manager.requestAudioFocus(request)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
                if(!focus){report(0);return;}
            }
            if(fx==null)init();
            if(!prepared[wanted])return;
            if(!playing[wanted]){
                tracks[wanted].setVolume(0,0);gain[wanted]=0;
                tracks[wanted].start();playing[wanted]=true;
            }
            startFade();report(1);
        }catch(Exception error){fallback();}
    }
    private void startFade(){ui.removeCallbacks(fade);ui.post(fade);}
    private final Runnable fade=new Runnable(){
        public void run(){
            if(!audible())return;
            boolean more=false;
            try{
                for(int i=1;i<=2;i++){
                    if(!playing[i])continue;
                    float target=i==wanted?level[i]*(duck?.24f:1f):0;
                    float delta=target-gain[i];
                    gain[i]=Math.abs(delta)<.002f?target:gain[i]+delta*(delta<0?.21f:.18f);
                    tracks[i].setVolume(gain[i],gain[i]);
                    if(gain[i]==0){tracks[i].pause();playing[i]=false;}
                    if(gain[i]!=target)more=true;
                }
                if(whirl!=0){
                    float target=holding&&wanted==1?(duck?.24f:1f):0;
                    whirlLevel+=Math.max(-.25f,Math.min(.25f,target-whirlLevel));
                    fx.setVolume(whirl,whirlLevel,whirlLevel);
                    if(whirlLevel==0)stopWhirl();
                    if(whirlLevel!=target)more=true;
                }
                if(more)ui.postDelayed(this,14);
            }catch(RuntimeException error){fallback();}
        }
    };
    private void stopWhirl(){
        if(whirl!=0&&fx!=null)fx.stop(whirl);
        holding=false;whirl=0;whirlLevel=0;
    }
    private void quiet(){
        ui.removeCallbacks(fade);
        stopWhirl();
        if(fx!=null)fx.autoPause();
        for(int i=1;i<=2;i++){
            if(!playing[i])continue;
            try{tracks[i].setVolume(0,0);tracks[i].pause();}catch(RuntimeException ignored){}
            playing[i]=false;gain[i]=0;
        }
        report(0);
    }
    @Override public void onAudioFocusChange(int what){
        if(destroyed||failed||!resumed||wanted==0)return;
        duck=what==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK;
        if(what==AudioManager.AUDIOFOCUS_LOSS_TRANSIENT){
            transientLoss=true;quiet();
        }else if(what==AudioManager.AUDIOFOCUS_LOSS){
            quiet();abandon();wanted=0;
        }else if(what==AudioManager.AUDIOFOCUS_GAIN||duck){
            transientLoss=false;focus=true;sync();
        }
    }
    private void abandon(){
        if(focus)manager.abandonAudioFocusRequest(request);
        focus=false;transientLoss=false;duck=false;
    }
    void resume(){resumed=true;sync();}
    void pause(){resumed=false;if(!failed){quiet();abandon();}}
    private void release(){
        ui.removeCallbacksAndMessages(null);
        abandon();
        if(fx!=null){fx.release();fx=null;}
        for(int i=1;i<=2;i++)if(tracks[i]!=null){tracks[i].release();tracks[i]=null;playing[i]=false;}
    }
    private void fallback(){
        if(failed||destroyed)return;
        failed=true;release();report(-1);
    }
    void destroy(){destroyed=true;release();}
}
