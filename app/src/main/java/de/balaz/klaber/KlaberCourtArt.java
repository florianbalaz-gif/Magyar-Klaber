package de.balaz.klaber;
import android.graphics.*;
import de.balaz.klaber.KlaberRules.*;

final class KlaberCourtArt {
 private static void poly(Canvas c,Paint p,int col,float... a){
  p.setStyle(Paint.Style.FILL);p.setColor(col);Path t=new Path();t.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)t.lineTo(a[i],a[i+1]);t.close();c.drawPath(t,p);
 }
 private static void line(Canvas c,Paint p,int color,float width,float x,float y,float a,float b){
  p.setColor(color);p.setStrokeWidth(width);c.drawLine(x,y,a,b,p);
 }
 static void draw(Canvas c,RectF box,Card card){
  Paint p=new Paint(3);int ink=0xff493322,gold=0xffbd8a39,red=0xffa52f36,green=0xff28614b,blue=0xff34597b,skin=0xffdfae79;
  int[] cloth={red,green,blue,red};int coat=cloth[card.suit.ordinal()];
  c.save();c.translate(box.left,box.top);c.scale(box.width()/100f,box.height()/160f);
  p.setColor(0xffead6a4);c.drawRect(0,0,100,160,p);
  for(int x=4;x<100;x+=8)for(int y=4;y<160;y+=8){
   poly(c,p,0xffd0b779,x,y-2,x+2,y,x,y+2,x-2,y);
  }
  p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);c.drawRect(1,1,99,159,p);p.setStyle(Paint.Style.FILL);
  c.save();half(c,p,card.rank,coat,ink,gold,red,green,blue,skin);
  c.rotate(180,50,80);half(c,p,card.rank,coat,ink,gold,red,green,blue,skin);c.restore();
  poly(c,p,gold,0,74,100,80,100,86,0,80);
  line(c,p,ink,1,0,74,100,80);line(c,p,ink,1,0,80,100,86);
  c.restore();
 }
 private static void half(Canvas c,Paint p,Rank rank,int coat,int ink,int gold,int red,int green,int blue,int skin){
  // Engraved architecture behind the figure.
  for(int x=8;x<98;x+=5)line(c,p,0xffc4a972,.6f,x,7,x-5,69);
  poly(c,p,ink,11,76,15,53,32,42,66,42,85,54,94,77);
  poly(c,p,coat,14,74,19,54,38,43,62,43,81,54,91,76);
  for(int i=0;i<8;i++){float x=20+i*8;line(c,p,gold,1,x,58,x+4,74);}
  poly(c,p,gold,35,44,43,42,50,57,58,42,67,46,54,72,44,72);
  poly(c,p,ink,44,45,56,45,55,61,50,67,45,60);
  for(int i=0;i<3;i++){p.setColor(gold);c.drawCircle(50,58+i*6,1.9f,p);}
  poly(c,p,ink,32,20,37,11,61,11,70,23,67,43,58,51,39,47,30,35);
  poly(c,p,skin,37,21,59,18,65,27,64,38,58,46,45,46,36,37);
  poly(c,p,0xffb97c51,59,23,66,27,62,34,65,36,59,41,57,32);
  line(c,p,ink,1.8f,39,28,47,26);line(c,p,ink,1.8f,53,26,60,28);
  p.setColor(ink);c.drawCircle(44,30,1.5f,p);c.drawCircle(57,30,1.5f,p);
  line(c,p,ink,1,50,29,48,35);line(c,p,ink,1,48,35,52,36);
  poly(c,p,ink,40,37,47,36,51,38,56,35,61,36,57,40,51,41,46,39);
  if(rank==Rank.KING){poly(c,p,ink,39,40,46,44,53,44,61,40,56,50,49,54,42,48);}
  if(rank==Rank.KING){
   poly(c,p,gold,32,20,29,8,39,14,49,4,58,14,70,7,67,21);
   for(int x=36;x<66;x+=7){p.setColor(red);c.drawCircle(x,18,1.7f,p);}
  }else{
   poly(c,p,coat,29,22,32,11,42,6,60,9,70,21);
   poly(c,p,gold,28,19,69,18,70,23,29,24);
   if(rank==Rank.OBER){poly(c,p,red,58,12,65,1,71,3,65,15);}
  }
  // Sword or staff, hands and embroidered cuffs.
  if(rank==Rank.KING){
   line(c,p,ink,4,77,64,82,28);line(c,p,gold,2,76,65,81,28);p.setColor(gold);c.drawCircle(82,26,4,p);
  }else{
   poly(c,p,0xffd3c7a6,17,56,11,17,18,8,22,18,22,55);
   line(c,p,ink,2,14,52,27,50);line(c,p,gold,2,19,53,22,67);
  }
  poly(c,p,gold,68,64,77,58,84,66,78,73);
  poly(c,p,skin,71,60,73,55,78,54,82,58,81,65,77,67);
  for(int i=0;i<3;i++)line(c,p,ink,.65f,74+i*2,57,75+i*2,62);
  for(int i=0;i<4;i++){float x=26+i*4;line(c,p,gold,.9f,x,53,x-3,62);}
 }
}
