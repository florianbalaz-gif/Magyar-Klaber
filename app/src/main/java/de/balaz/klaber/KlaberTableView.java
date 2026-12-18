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
 private int active=-1, motionSeat=-1, collectWinner=-1, collectLeader;
 private final String[] reactions=new String[4]; private final long[] reactionUntil=new long[4];
 public void setReaction(int seat,String emoji,long duration){if(seat<0||seat>3)return;reactions[seat]=emoji;reactionUntil[seat]=now()+duration;invalidate();postInvalidateDelayed(duration+20);}
 private boolean flash;
 private long motionStart,dealStart,collectStart,callStart;
 private List<KlaberRules.Card> collected=Collections.emptyList();
 private static long now(){return android.os.SystemClock.uptimeMillis();}
 public void setActive(int seat){active=seat;invalidate();}
 public void animatePlay(int seat){motionSeat=seat;motionStart=now();invalidate();}
 public void animateDeal(){dealStart=now();invalidate();}
 public void animateCollect(List<KlaberRules.Card> cards,int leader,int winner,boolean opponent){
  flash=opponent;
  collected=new ArrayList<>(cards);collectLeader=leader;collectWinner=winner;collectStart=now();invalidate();
 }
 private float progress(long start,long duration){return start==0?1:Math.min(1,(now()-start)/(float)duration);}
 private void back(Canvas c,float x,float y,float width,float height){
  RectF r=new RectF(x-width/2,y-height/2,x+width/2,y+height/2);
  fill(c,r,0xffd5a755,width*.1f);r.inset(width*.07f,height*.05f);fill(c,r,0xff234e38,width*.08f);
  p.setColor(0xffc7a263);c.drawLine(r.left,r.top,r.right,r.bottom,p);c.drawLine(r.right,r.top,r.left,r.bottom,p);
 }
 private void drawCards(Canvas c,List<KlaberRules.Card> list,int first,float w,float h,float t,boolean collect){
  float cw=Math.min(w*.13f,h*.17f),ch=cw*292f/192f;
  float[] cx={w*.5f,w*.35f,w*.5f,w*.65f},cy={h*.68f,h*.50f,h*.32f,h*.50f};
  float[] sx={w*.5f,w*.13f,w*.5f,w*.87f},sy={h*.89f,h*.50f,h*.12f,h*.50f};
  float ease=1-(float)Math.pow(1-t,3);
  for(int i=0;i<list.size()&&i<4;i++){int seat=(first+i+4)%4;float x=cx[seat],y=cy[seat],scale=1;
   if(collect){x+=(sx[collectWinner]-x)*ease;y+=(sy[collectWinner]-y)*ease;scale=1-.6f*ease;}
   else if(seat==motionSeat&&t<1){x=sx[seat]+(x-sx[seat])*ease;y=sy[seat]+(y-sy[seat])*ease;scale=.72f+.28f*ease;}
   KlaberCardArt.draw(c,new RectF(x-cw*scale/2,y-ch*scale/2,x+cw*scale/2,y+ch*scale/2),list.get(i),true);
  }
 }
 public static int preferredHeight(Context c){
  float d=c.getResources().getDisplayMetrics().density;
  return Math.round(Math.min(390*d,Math.max(230*d,(c.getResources().getDisplayMetrics().widthPixels-32)*.78f)));
 }
 public KlaberTableView(Context c){super(c);if(felt==null)felt=BitmapFactory.decodeResource(c.getResources(),R.drawable.felt_table);}
 public KlaberTableView(Context c,List<KlaberRules.Card> cards,int leader){this(c);this.cards=new ArrayList<>(cards);this.leader=leader;}
 public KlaberTableView(Context c,List<KlaberRules.Card> cards,int leader,String[] names){this(c,cards,leader);this.names=names.clone();}
 public void setSeat(int seat,String name,Bitmap photo){if(seat<0||seat>3)return;names[seat]=name;photos[seat]=photo;invalidate();}
 public void setTrump(int seat,KlaberRules.Suit suit){trumpSeat=seat;trump=suit;invalidate();}
 public void setCall(int seat,String text,long duration){callSeat=seat;call=text==null?"":text;callStart=now();callUntil=callStart+duration;invalidate();}
 public static Bitmap avatar(Context c,int index){int i=Math.floorMod(index,4);if(defaults[i]==null)defaults[i]=BitmapFactory.decodeResource(c.getResources(),AVATARS[i]);return defaults[i];}
 private void fill(Canvas c,RectF r,int color,float rad){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(r,rad,rad,p);}
 private void label(Canvas c,String s,float x,float y,float size){p.setShader(null);p.setColor(0xffffe2a5);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextSize(size);c.drawText(s,x,y,p);}
 private String symbol(KlaberRules.Suit s){switch(s){case HERZ:return "♥";case SCHELLEN:return "♢";case BLATT:return "♠";default:return "♣";}}
 @Override protected void onDraw(Canvas c){
  super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
  p.setColor(-1);c.drawBitmap(felt,null,new RectF(0,0,w,h),p);
  float r=Math.min(w*.075f,h*.085f);
  float[] xs={w*.5f,w*.13f,w*.5f,w*.87f};
  float[] ys={h*.89f,h*.50f,h*.12f,h*.50f};
  float textSize=Math.max(9*w/360, r*.57f);
  for(int i=0;i<4;i++){
   float x=xs[i],y=ys[i];
   if(i==trumpSeat&&trump!=null){p.setColor(0xfff6cf73);c.drawCircle(x,y,r*1.17f,p);}
   if(i==active){
    float pulse=.5f+.5f*(float)Math.sin(now()/220.0);
    p.setColor(0x55ffd476);c.drawCircle(x,y,r*(1.22f+.12f*pulse),p);
    p.setColor(0xffffd477);c.drawCircle(x,y,r*1.13f,p);postInvalidateOnAnimation();
   }
   p.setColor(0xffd5a755);c.drawCircle(x,y,r*1.09f,p);
   Bitmap b=photos[i];if(b==null)b=avatar(getContext(),i);
   c.save();Path clip=new Path();clip.addCircle(x,y,r,Path.Direction.CW);c.clipPath(clip);
   int size=Math.min(b.getWidth(),b.getHeight());Rect src=new Rect((b.getWidth()-size)/2,(b.getHeight()-size)/2,(b.getWidth()+size)/2,(b.getHeight()+size)/2);
   p.setColor(-1);c.drawBitmap(b,src,new RectF(x-r,y-r,x+r,y+r),p);c.restore();
   float ly=i==0?y-r*1.16f:y+r+textSize;
   String name=names[i]==null?"Spieler":names[i];
   p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextSize(textSize);
   float maxWidth=w*(i==1||i==3?.25f:.42f);
   if(p.measureText(name)>maxWidth){
    while(name.length()>1&&p.measureText(name+"…")>maxWidth)name=name.substring(0,name.length()-1);
    name=name+"…";
   }
   label(c,name,x,ly,textSize);
   if(reactions[i]!=null&&now()<reactionUntil[i]){p.setShader(null);p.setColor(-1);p.setTypeface(Typeface.DEFAULT);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(r*1.35f);c.drawText(reactions[i],Math.min(w-r,Math.max(r,x+r*.7f)),Math.max(r*1.3f,y-r*.6f),p);}
   if(i==trumpSeat&&trump!=null){
    float bx=x+r*.94f,by=y+r*.38f;
    p.setColor(0xffb98a39);c.drawCircle(bx,by,r*.48f,p);
    p.setColor(0xff173b2b);c.drawCircle(bx,by,r*.40f,p);
    KlaberCardArt.symbol(c,p,trump,bx,by,r*.29f,trump==KlaberRules.Suit.HERZ?0xffef6570:0xffffcf73);
   }
  }
  float collecting=progress(collectStart,850);
  if(collecting<1&&collectWinner>=0&&collectWinner<4){
   drawCards(c,collected,collectLeader,w,h,collecting,true);
   if(flash&&collecting<.65f){float q=collecting/.65f;int alpha=(int)(105*(1-q));
    p.setShader(new RadialGradient(w/2,h/2,w*.36f,(alpha<<24)|0x00ffd674,0x00ffd674,Shader.TileMode.CLAMP));
    c.drawCircle(w/2,h/2,w*.36f,p);p.setShader(null);}
   postInvalidateOnAnimation();
  }else if(!cards.isEmpty()){
   float t=progress(motionStart,260);drawCards(c,cards,leader,w,h,t,false);if(t<1)postInvalidateOnAnimation();
  }
  float dealing=progress(dealStart,1050);
  if(dealing<1){
   float[] ex={w*.5f,w*.18f,w*.5f,w*.82f},ey={h*.80f,h*.51f,h*.23f,h*.51f};
   for(int i=0;i<8;i++){float q=Math.max(0,Math.min(1,dealing*8-i));if(q<=0||q>=1)continue;
    int seat=i%4;float x=w*.5f+(ex[seat]-w*.5f)*q,y=h*.5f+(ey[seat]-h*.5f)*q;
    c.save();c.rotate((q-.5f)*24,x,y);back(c,x,y,w*.09f,w*.135f);c.restore();
   }postInvalidateOnAnimation();
  }
  if(callSeat>=0&&callSeat<4&&!call.isEmpty()&&android.os.SystemClock.uptimeMillis()<callUntil){
   float x=xs[callSeat],y=ys[callSeat]-r*1.12f;
   p.setTextSize(textSize*1.15f);float bw=Math.min(w*.40f,p.measureText(call)+textSize*1.5f),bh=textSize*1.8f;
   x=Math.max(bw/2+3,Math.min(w-bw/2-3,x));float top=Math.max(2,y-bh-textSize*.25f);
   float appear=Math.min(1,(now()-callStart)/180f);
   c.save();c.scale(.88f+.12f*appear,.88f+.12f*appear,x,top+bh/2);
   fill(c,new RectF(x-bw/2-1,top-1,x+bw/2+1,top+bh+1),0xffd5a755,bh/2);
   fill(c,new RectF(x-bw/2,top,x+bw/2,top+bh),0xff173b2b,bh/2);
   Path tail=new Path();tail.moveTo(x-5,top+bh-1);tail.lineTo(x+5,top+bh-1);tail.lineTo(x,top+bh+5);tail.close();p.setColor(0xffd5a755);c.drawPath(tail,p);
   label(c,call,x,top+bh*.70f,textSize*1.15f);c.restore();if(appear<1)postInvalidateOnAnimation();postInvalidateDelayed(Math.max(1,callUntil-android.os.SystemClock.uptimeMillis()));
  }
 }
}
