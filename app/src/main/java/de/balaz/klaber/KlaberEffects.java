package de.balaz.klaber;
import android.content.Context;
import android.graphics.Color;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.Locale;
public final class KlaberEffects implements AutoCloseable {
 private final TextToSpeech speech;
 private boolean ready, sound=true, animations=true, closed;
 public KlaberEffects(Context context){
 speech=new TextToSpeech(context.getApplicationContext(),status->{ready=status==TextToSpeech.SUCCESS&&!closed;});
 }
 public void configure(boolean sound,boolean animations){this.sound=sound;this.animations=animations;}
 public void announce(FrameLayout overlay,String player,String call){
 if(closed)return;
 if(sound&&ready){speech.setLanguage(Locale.GERMAN);speech.speak(call,TextToSpeech.QUEUE_ADD,null,java.util.UUID.randomUUID().toString());}
 TextView banner=new TextView(overlay.getContext());
 banner.setText(player+"\n"+call);banner.setGravity(Gravity.CENTER);
 banner.setTextSize(32);banner.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
 banner.setTextColor(call.contains("KONTRA")?0xffff7650:0xffffd477);
 banner.setShadowLayer(12,0,0,0xff000000);
 FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER);
 overlay.addView(banner,lp);
 if(animations){banner.setScaleX(.65f);banner.setScaleY(.65f);banner.setAlpha(0f);banner.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(220).start();}
 banner.postDelayed(()->{if(animations)banner.animate().alpha(0f).setDuration(220).withEndAction(()->overlay.removeView(banner)).start();else overlay.removeView(banner);},1400);
 }
 @Override public void close(){closed=true;ready=false;speech.stop();speech.shutdown();}
}
