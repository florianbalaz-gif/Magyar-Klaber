package de.balaz.klaber;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;

public class KlaberTableView extends View {
 private final Paint p=new Paint(3);
 private List<KlaberRules.Card> cards=Collections.emptyList();
 private int leader;
 public static int preferredHeight(Context c){
  float density=c.getResources().getDisplayMetrics().density;
  int width=c.getResources().getDisplayMetrics().widthPixels;
  return Math.round(Math.min(440*density,Math.max(240*density,(width-32)*.96f)));
 }
 private final Bitmap[] photos=new Bitmap[4];
 public void setSeat(int seat,String name,Bitmap photo){if(seat<0||seat>3)return;names[seat]=name;photos[seat]=photo;invalidate();}
 private String[] names={"Du","KI 1","Partner","KI 2"};
 public KlaberTableView(Context c,List<KlaberRules.Card> cards,int leader,String[] names){this(c,cards,leader);this.names=names.clone();}
 public KlaberTableView(Context c){super(c);}
 public KlaberTableView(Context c,List<KlaberRules.Card> cards,int leader){this(c);this.cards=new ArrayList<>(cards);this.leader=leader;}
 private void fill(Canvas c,RectF r,int color,float rad){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(r,rad,rad,p);}
 private void label(Canvas c,String s,float x,float y,float size){p.setShader(null);p.setColor(0xffefd49a);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextSize(size);c.drawText(s,x,y,p);}
 private static void shape(Canvas c,Paint p,int color,float... xy){p.setColor(color);p.setStyle(Paint.Style.FILL);Path a=new Path();a.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)a.lineTo(xy[i],xy[i+1]);a.close();c.drawPath(a,p);}
 public static void portrait(Canvas c,float x,float y,float r,int seat){
  Paint q=new Paint(3);int[] coats={0xff365a83,0xff963a36,0xff365f48,0xff705285};
  c.save();c.translate(x,y);c.scale(r,r);
  q.setColor(0xffc7a263);c.drawCircle(0,0,1.08f,q);
  q.setColor(0xff30251e);c.drawCircle(0,0,1,q);
  Path clip=new Path();clip.addCircle(0,0,.94f,Path.Direction.CW);c.clipPath(clip);
  q.setShader(new LinearGradient(-1,-1,1,1,0xff806442,0xff342a24,Shader.TileMode.CLAMP));c.drawRect(-1,-1,1,1,q);q.setShader(null);
  shape(c,q,coats[seat%4],-1,1,-.77f,.47f,-.27f,.25f,.27f,.25f,.77f,.47f,1,1);
  shape(c,q,0xffd0a15a,-.27f,.28f,0,.73f,.27f,.28f,.13f,.26f,0,.52f,-.13f,.26f);
  for(int i=0;i<3;i++){q.setColor(0xffe6bd69);c.drawCircle(0,.72f+i*.12f,.038f,q);}
  q.setColor(0xff352218);c.drawOval(-.47f,-.69f,.47f,.36f,q);
  q.setColor(0xffd59a70);c.drawOval(-.34f,-.54f,.34f,.29f,q);
  q.setColor(0xffae704e);c.drawOval(-.39f,-.19f,-.28f,.03f,q);c.drawOval(.28f,-.19f,.39f,.03f,q);
  q.setColor(0xff39251d);c.drawOval(-.23f,-.24f,-.12f,-.16f,q);c.drawOval(.12f,-.24f,.23f,-.16f,q);
  q.setStrokeWidth(.04f);c.drawLine(-.25f,-.3f,-.1f,-.32f,q);c.drawLine(.1f,-.32f,.25f,-.3f,q);
  c.drawOval(-.24f,.01f,0,.10f,q);c.drawOval(0,.01f,.24f,.10f,q);
  if(seat%2==1){shape(c,q,0xff493025,-.28f,.08f,0,.36f,.28f,.08f,.1f,.19f,-.1f,.19f);}
  shape(c,q,coats[seat%4],-.48f,-.48f,-.37f,-.79f,.28f,-.82f,.47f,-.48f);
  shape(c,q,0xffd6a64f,-.48f,-.53f,.45f,-.53f,.49f,-.42f,-.5f,-.42f);
  if(seat%2==0){shape(c,q,0xffac3934,.28f,-.68f,.53f,-.99f,.64f,-.91f,.41f,-.61f);}
  c.restore();
 }
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);float w=getWidth(),h=getHeight(),u=Math.min(w,h)/100f;if(u<=0)return;
  c.drawColor(0xff17130f);
  p.setShader(new LinearGradient(0,0,w,h,new int[]{0xff432719,0xffa17145,0xff392014},null,Shader.TileMode.CLAMP));
  c.drawRoundRect(new RectF(u,u,w-u,h-u),8*u,8*u,p);
  fill(c,new RectF(3*u,3*u,w-3*u,h-3*u),0xffbd9450,7*u);
  RectF felt=new RectF(4*u,4*u,w-4*u,h-4*u);
  p.setShader(new RadialGradient(w/2,h/2,Math.max(w,h)*.65f,0xff357355,0xff092c23,Shader.TileMode.CLAMP));c.drawRoundRect(felt,6*u,6*u,p);p.setShader(null);
  float r=Math.min(8*u,w*.085f);float[] xs={w*.5f,w*.13f,w*.5f,w*.87f};float[] ys={h-r*1.35f,h*.49f,r*1.35f,h*.49f};
  for(int i=0;i<4;i++){if(photos[i]==null)portrait(c,xs[i],ys[i],r,i);
   else {Paint pic=new Paint(3);pic.setColor(0xffc7a263);c.drawCircle(xs[i],ys[i],r*1.08f,pic);
    c.save();Path clip=new Path();clip.addCircle(xs[i],ys[i],r*.94f,Path.Direction.CW);c.clipPath(clip);
    Bitmap b=photos[i];int size=Math.min(b.getWidth(),b.getHeight());Rect src=new Rect((b.getWidth()-size)/2,(b.getHeight()-size)/2,(b.getWidth()+size)/2,(b.getHeight()+size)/2);
    c.drawBitmap(b,src,new RectF(xs[i]-r,ys[i]-r,xs[i]+r,ys[i]+r),pic);c.restore();}
   float ly=i==0?ys[i]-r*1.13f:ys[i]+r*1.65f;label(c,names[i],xs[i],ly,Math.min(3.2f*u,14*u));}
  if(cards.isEmpty()){label(c,"MAGYAR KLÁBER",w/2,h*.54f,5*u);}
  else{float cw=Math.min(w*.205f,h*.205f),ch=cw*1.48f;float[] cx={w*.5f,w*.32f,w*.5f,w*.68f},cy={h*.72f,h*.5f,h*.28f,h*.5f};
   for(int i=0;i<cards.size();i++){int seat=(leader+i)%4;KlaberCardArt.draw(c,new RectF(cx[seat]-cw/2,cy[seat]-ch/2,cx[seat]+cw/2,cy[seat]+ch/2),cards.get(i),true);}}
 }
}

