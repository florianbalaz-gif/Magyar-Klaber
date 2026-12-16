package de.balaz.klaber;
import android.content.Context;
import android.graphics.*;
import android.view.View;
public class KlaberTableView extends View {
 private final Paint p=new Paint(3);
 public KlaberTableView(Context c){super(c);}
 private void fill(Canvas c,RectF r,int color,float radius){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(r,radius,radius,p);}
 private void label(Canvas c,String s,float x,float y,float size){p.setShader(null);p.setColor(0xffefd49a);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextSize(size);c.drawText(s,x,y,p);}
 @Override protected void onDraw(Canvas c){
 super.onDraw(c);float w=getWidth(),h=getHeight(),u=Math.min(w,h)/100f;
 c.drawColor(0xff17130f);
 RectF outer=new RectF(2*u,2*u,w-2*u,h-2*u);
 p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff432719,0xff92603b,0xff392014},null,Shader.TileMode.CLAMP));c.drawRoundRect(outer,9*u,9*u,p);
 fill(c,new RectF(5*u,5*u,w-5*u,h-5*u),0xffbd9450,8*u);
 RectF felt=new RectF(6*u,6*u,w-6*u,h-6*u);
 p.setShader(new RadialGradient(w/2,h/2,Math.max(w,h)*.65f,new int[]{0xff28694c,0xff092c23},null,Shader.TileMode.CLAMP));c.drawRoundRect(felt,7*u,7*u,p);
 label(c,"PARTNER",w/2,13*u,3.5f*u);
 label(c,"KI 1",15*u,h/2,3*u);label(c,"KI 2",w-15*u,h/2,3*u);
 label(c,"MAGYAR KLÁBER",w/2,h/2,5*u);
 label(c,"DU",w/2,h-9*u,3.5f*u);
 }
}
