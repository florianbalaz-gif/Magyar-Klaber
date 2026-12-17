package de.balaz.klaber;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;
public final class VictoryView extends View {
 private final Paint p=new Paint(3);
 private final float[] x=new float[64],y=new float[64],speed=new float[64];
 private final long start=SystemClock.uptimeMillis();
 private final String title;
 public VictoryView(Context c,String title){super(c);this.title=title;Random r=new Random(31);
  for(int i=0;i<x.length;i++){x[i]=r.nextFloat();y[i]=r.nextFloat();speed[i]=.6f+r.nextFloat()*.8f;}setContentDescription(title);}
 @Override protected void onDraw(Canvas c){
  float w=getWidth(),h=getHeight(),t=(SystemClock.uptimeMillis()-start)/1000f;
  p.setShader(new LinearGradient(0,0,w,h,0xff254c36,0xff102f25,Shader.TileMode.CLAMP));c.drawRoundRect(new RectF(2,2,w-2,h-2),20,20,p);p.setShader(null);
  if(t<3.5f){for(int i=0;i<x.length;i++){float yy=((y[i]+t*speed[i]*.32f)%1)*h;
   float xx=x[i]*w+(float)Math.sin(t*3+i)*8;p.setColor(i%3==0?0xffffe6a2:0xffc99945);
   c.save();c.rotate(t*140+i*19,xx,yy);c.drawRect(xx-2,yy-5,xx+2,yy+5,p);c.restore();}}
  p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextSize(Math.min(w/14,h/5));p.setColor(0xffffdf93);p.setShadowLayer(7,0,2,0xff101b12);
  c.drawText(title,w/2,h*.55f,p);p.clearShadowLayer();if(t<3.5f)postInvalidateOnAnimation();
 }
}
