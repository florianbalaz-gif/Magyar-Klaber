package de.balaz.klaber;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import java.util.Locale;
final class GameAudio implements AutoCloseable {
 private final Context context;
 private final SoundPool pool;
 private final int snap;
 private TextToSpeech speech;
 private boolean ready,closed;
 GameAudio(Context c){
  context=c.getApplicationContext();
  pool=new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
  snap=pool.load(context,R.raw.trick_snap,1);
  speech=new TextToSpeech(context,status->{ready=status==TextToSpeech.SUCCESS&&!closed;if(ready&&speech!=null)speech.setLanguage(Locale.GERMAN);});
 }
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("audio",0);}
 static float volume(Context c,String key){return prefs(c).getFloat(key,key.equals("music")?.35f:.8f);}
 void say(String words){if(!closed&&ready&&speech!=null){Bundle b=new Bundle();b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,volume(context,"sfx"));if(volume(context,"sfx")>0)speech.speak(words,TextToSpeech.QUEUE_ADD,b,java.util.UUID.randomUUID().toString());}}
 void stopSpeech(){if(!closed&&speech!=null)speech.stop();}
 void snap(){if(!closed){float v=volume(context,"sfx");if(v>0)pool.play(snap,v,v,1,0,1);}}
 public void close(){closed=true;pool.release();if(speech!=null){speech.stop();speech.shutdown();}}
}
