package de.balaz.klaber;
import android.content.Context;
import android.media.MediaPlayer;

final class KlaberMusic {
 private final Context context;
 private MediaPlayer player;
 private float volume=.35f;
 KlaberMusic(Context context){this.context=context.getApplicationContext();}
 void volume(float v){volume=Math.max(0,Math.min(1,v));if(player!=null)player.setVolume(volume,volume);}
 void start(){
  if(player!=null)return;
  try{player=MediaPlayer.create(context,R.raw.violin_csardas);
   if(player!=null){player.setLooping(true);player.setVolume(volume,volume);player.start();}
  }catch(RuntimeException e){stop();}
 }
 void stop(){if(player!=null){player.release();player=null;}}
}
