package de.balaz.klaber;
import android.media.*;
import java.util.concurrent.atomic.AtomicInteger;

// Original instrumental tune, synthesized locally with bowed-string harmonics.
final class KlaberMusic {
 private volatile AudioTrack track;
 private final AtomicInteger generation=new AtomicInteger();
 private volatile float volume=.35f;
 void volume(float v){volume=Math.max(0,Math.min(1,v));AudioTrack t=track;if(t!=null)try{t.setVolume(volume);}catch(IllegalStateException ignored){}}
 void stop(){generation.incrementAndGet();AudioTrack t=track;track=null;if(t!=null){try{t.pause();t.flush();t.release();}catch(IllegalStateException ignored){}}}
 void start(){
  stop();int token=generation.get();
  new Thread(()->{
   AudioTrack local=null;
   try{
    int rate=22050;double beat=.27;int unit=(int)(rate*beat);
    int[] tune={74,76,77,76,74,73,74,69,70,69,67,69,73,74,76,73,
      74,77,81,79,77,76,74,72,70,72,73,76,74,0,69,73,
      74,76,77,79,81,79,77,76,77,76,74,73,74,69,70,73,
      74,77,76,74,70,72,73,76,74,73,74,0,69,73,74,0};
    int[] bass={50,45,46,45,50,48,46,45};
    int[][] chords={{62,65,69},{61,64,69},{62,65,70},{61,64,69},
      {62,65,69},{60,64,67},{62,65,70},{61,64,69}};
    short[] pcm=new short[unit*tune.length];
    double phase=0;
    for(int n=0;n<pcm.length;n++){
     int step=n/unit, pos=n%unit, bar=(step/8)%8;double t=pos/(double)rate;
     int note=tune[step];double v=0;
     if(note>0){
      double hz=440*Math.pow(2,(note-69)/12.0);
      phase+=2*Math.PI*hz/rate*(1+.008*Math.sin(2*Math.PI*5.7*t)+.014*Math.exp(-t*45));
      double env=Math.min(1,t*100)*Math.min(1,(unit-pos)/(rate*.018));
      v+=env*(.32*Math.sin(phase)+.16*Math.sin(2*phase)+.11*Math.sin(3*phase)+.055*Math.sin(4*phase)+.03*Math.sin(5*phase));
     }
     int beatIn=step%4;
     if(beatIn==0){double hz=440*Math.pow(2,(bass[bar]-69)/12.0);v+=.24*Math.exp(-t*13)*Math.sin(2*Math.PI*hz*t);}
     if(beatIn==2 || beatIn==3){
      for(int note2:chords[bar]){double hz=440*Math.pow(2,(note2-69)/12.0);v+=.065*Math.exp(-t*24)*Math.sin(2*Math.PI*hz*t);}
     }
     pcm[n]=(short)(Math.max(-.95,Math.min(.95,v))*30000);
    }
    if(generation.get()!=token)return;
    local=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
      .setAudioFormat(new AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
      .setBufferSizeInBytes(pcm.length*2).setTransferMode(AudioTrack.MODE_STATIC).build();
    local.write(pcm,0,pcm.length);local.setLoopPoints(0,pcm.length,-1);local.setVolume(volume);
    synchronized(this){if(generation.get()!=token){local.release();return;}track=local;local.play();}
   }catch(Exception ignored){if(local!=null&&track!=local)try{local.release();}catch(Exception e){}}
  },"Klaber instrumental").start();
 }
}
