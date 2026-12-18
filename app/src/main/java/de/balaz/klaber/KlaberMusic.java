package de.balaz.klaber;
import android.content.Context;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

final class KlaberMusic {
 private final Context context;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private MediaPlayer player,previous;
 private float volume=.35f;
 private int stage=0;
 KlaberMusic(Context context){this.context=context.getApplicationContext();}
 void volume(float v){volume=Math.max(0,Math.min(1,v));if(player!=null)player.setVolume(volume,volume);if(previous!=null)previous.setVolume(0,0);}
 void start(){if(player==null)open(stage);}
 private int resource(int s){return s==1?R.raw.cafe_reizen:s==2?R.raw.cafe_finale:R.raw.cafe_quartet;}
 private void open(int s){
  try{
   try(android.content.res.AssetFileDescriptor fd=context.getAssets().openFd("assets/music/"+new String[]{"cafe","play","final"}[s]+".ogg")){
    player=new MediaPlayer();player.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());player.prepare();
   }catch(Exception e){if(player!=null)player.release();player=MediaPlayer.create(context,resource(s));}
   if(player!=null){player.setLooping(true);player.setVolume(volume,volume);player.start();}}catch(RuntimeException e){if(player!=null)player.release();player=null;}
 }
 void stage(int next){
  next=Math.max(0,Math.min(2,next));if(next==stage)return;stage=next;
  if(player==null)return;
  handler.removeCallbacksAndMessages(null);if(previous!=null)previous.release();previous=player;player=null;open(stage);
  if(player==null){player=previous;previous=null;return;}
  final long start=SystemClock.uptimeMillis();handler.post(new Runnable(){public void run(){
   if(player==null||previous==null)return;
   float t=Math.min(1,(SystemClock.uptimeMillis()-start)/700f);
   player.setVolume(volume*t,volume*t);previous.setVolume(volume*(1-t),volume*(1-t));
   if(t<1)handler.postDelayed(this,30);else{previous.release();previous=null;}
  }});
 }
 void stop(){handler.removeCallbacksAndMessages(null);if(player!=null){player.release();player=null;}if(previous!=null){previous.release();previous=null;}}
}
