package de.balaz.klaber;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;

public class KlaberTableView extends View {
 static final int[] AVATARS={R.drawable.player_0,R.drawable.player_1,R.drawable.player_2,R.drawable.player_3};
 private final Paint p=new Paint(3);
 private List<KlaberRules.Card> cards=Collections.emptyList();
 private int leader, trumpSeat=-1, callSeat=-1;
 private KlaberRules.Suit trump;
 private String call="";
 private long callUntil;
 private final Bitmap[] photos=new Bitmap[4];
 private static Bitmap felt; private static final Bitmap[] defaults=new Bitmap[4];
 private String[] names={"Du","KI 1","Partner","KI 2"};
 public static int preferredHeight(Context c){
  float d=c.getResources().getDisplayMetrics().density;
  return Math.round(Math.min(390*d,Math.max(230*d,(c.getResources().getDisplayMetrics().widthPixels-32)*.78f)));
 }
 public KlaberTableView(Context c){super(c);if(felt==null)felt=BitmapFactory.decodeResource(c.getResources(),R.drawable.felt_table);}
 public KlaberTableView(Context c,List<KlaberRules.Card> cards,int leader){this(c);this.cards=new ArrayList<>(cards);this.leader=leader;}
 public KlaberTableView(Context c,List<KlaberRules.Card> cards,int leader,String[] names){this(c,cards,leader);this.names=names.clone();}
 public void setSeat(int seat,String name,Bitmap photo){if(seat<0||seat>3)return;names[seat]=name;photos[seat]=photo;invalidate();}
 public void setTrump(int seat,KlaberRules.Suit suit){trumpSeat=seat;trump=suit;invalidate();}
 public void setCall(int seat,String text,long duration){callSeat=seat;call=text==null?"":text;callUntil=android.os.SystemClock.uptimeMillis()+duration;invalidate();}
 public static Bitmap avatar(Context c,int index){int i=Math.floorMod(index,4);if(defaults[i]==null)defaults[i]=BitmapFactory.decodeResource(c.getResources(),AVATARS[i]);return defaults[i];}
 private void fill(Canvas c,RectF r,int color,float rad){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(r,rad,rad,p);}
 private void label(Canvas c,String s,float x,float y,float size){p.setShader(null);p.setColor(0xffffe2a5);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextSize(size);c.drawText(s,x,y,p);}
 private String symbol(KlaberRules.Suit s){switch(s){case HERZ:return "♥";case SCHELLEN:return "♢";case BLATT:return "♠";default:return "♣";}}
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
  p.setColor(-1);c.drawBitmap(felt,null,new RectF(0,0,w,h),p);
  float r=Math.min(w*.085f,h*.12f);
  float[] xs={w*.5f,w*.13f,w*.5f,w*.87f};
  float[] ys={h-r*1.35f,h*.51f,r*2.65f,h*.51f};
  float textSize=Math.max(10*w/360, r*.51f);
  for(int i=0;i<4;i++){
   float x=xs[i],y=ys[i];
   p.setColor(0xffd5a755);c.drawCircle(x,y,r*1.09f,p);
   Bitmap b=photos[i];if(b==null)b=avatar(getContext(),i);
   c.save();Path clip=new Path();clip.addCircle(x,y,r,Path.Direction.CW);c.clipPath(clip);
   int size=Math.min(b.getWidth(),b.getHeight());Rect src=new Rect((b.getWidth()-size)/2,(b.getHeight()-size)/2,(b.getWidth()+size)/2,(b.getHeight()+size)/2);
   p.setColor(-1);c.drawBitmap(b,src,new RectF(x-r,y-r,x+r,y+r),p);c.restore();
   float ly=i==0?y-r*1.16f:y+r+textSize;
   label(c,names[i]==null?"Spieler":names[i],x,ly,textSize);
   if(i==trumpSeat&&trump!=null){
    float bx=x+r*.94f,by=y+r*.38f;
    p.setColor(0xffb98a39);c.drawCircle(bx,by,r*.48f,p);
    p.setColor(0xff173b2b);c.drawCircle(bx,by,r*.40f,p);
    KlaberCardArt.symbol(c,p,trump,bx,by,r*.29f,trump==KlaberRules.Suit.HERZ?0xffef6570:0xffffcf73);
   }
  }
  if(cards.isEmpty()){label(c,"MAGYAR KLÁBER",w/2,h*.54f,Math.min(w*.045f,h*.075f));}
  else{
   float cw=Math.min(w*.17f,h*.22f),ch=cw*1.48f;
   float[] cx={w*.5f,w*.34f,w*.5f,w*.66f},cy={h*.69f,h*.49f,h*.31f,h*.49f};
   for(int i=0;i<cards.size()&&i<4;i++){int seat=(leader+i+4)%4;
    KlaberCardArt.draw(c,new RectF(cx[seat]-cw/2,cy[seat]-ch/2,cx[seat]+cw/2,cy[seat]+ch/2),cards.get(i),true);}
  }
  if(callSeat>=0&&callSeat<4&&!call.isEmpty()&&android.os.SystemClock.uptimeMillis()<callUntil){
   float x=xs[callSeat],y=ys[callSeat]-r*1.12f;
   p.setTextSize(textSize*1.15f);float bw=Math.min(w*.40f,p.measureText(call)+textSize*1.5f),bh=textSize*1.8f;
   x=Math.max(bw/2+3,Math.min(w-bw/2-3,x));float top=Math.max(2,y-bh-textSize*.25f);
   fill(c,new RectF(x-bw/2-1,top-1,x+bw/2+1,top+bh+1),0xffd5a755,bh/2);
   fill(c,new RectF(x-bw/2,top,x+bw/2,top+bh),0xff173b2b,bh/2);
   Path tail=new Path();tail.moveTo(x-5,top+bh-1);tail.lineTo(x+5,top+bh-1);tail.lineTo(x,top+bh+5);tail.close();p.setColor(0xffd5a755);c.drawPath(tail,p);
   label(c,call,x,top+bh*.70f,textSize*1.15f);postInvalidateDelayed(Math.max(1,callUntil-android.os.SystemClock.uptimeMillis()));
  }
 }
}
