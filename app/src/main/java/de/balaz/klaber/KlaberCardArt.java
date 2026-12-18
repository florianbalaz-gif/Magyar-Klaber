package de.balaz.klaber;
import android.graphics.*;
import de.balaz.klaber.KlaberRules.*;

final class KlaberCardArt {
 // The exact same four sprite sheets are served by Firebase Hosting.
 private static Bitmap[] cards;
 private static final Paint CARD_PAINT=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 static void init(android.content.Context ctx){
  if(cards!=null)return;
  Bitmap[] sheets=new Bitmap[4];
  for(int s=0;s<4;s++)try(java.io.InputStream in=ctx.getAssets().open("assets/deck/suit-"+s+".webp")){
   sheets[s]=BitmapFactory.decodeStream(in);
   if(sheets[s]==null||sheets[s].getWidth()!=1536||sheets[s].getHeight()!=292)
    throw new IllegalStateException("Ungültiges Kartenblatt "+s);
  }catch(java.io.IOException e){throw new IllegalStateException("Kartenblatt fehlt",e);}
  cards=sheets;
 }
 static void draw(Canvas c,RectF r,Card card,boolean enabled){
  Bitmap sheet=cards[card.suit.ordinal()];
  int i=card.rank.ordinal();Rect src=new Rect(i*192,0,(i+1)*192,292);
  c.save();
  Path clip=new Path();clip.addRoundRect(r,r.width()*.055f,r.width()*.055f,Path.Direction.CW);
  c.clipPath(clip);c.drawBitmap(sheet,src,r,CARD_PAINT);c.restore();
 }
    static void symbol(Canvas c,Paint p,Suit suit,float x,float y,float s,int color){
        c.save();c.translate(x,y);c.scale(s,s);p.setColor(color);p.setStyle(Paint.Style.FILL);
        Path path=new Path();
        switch(suit){
            case HERZ:
                path.moveTo(0,.92f);path.cubicTo(-1.5f,-.05f,-.9f,-1.2f,0,-.55f);path.cubicTo(.9f,-1.2f,1.5f,-.05f,0,.92f);path.close();c.drawPath(path,p);break;
            case BLATT:
                path.moveTo(0,-1);path.cubicTo(-1.35f,-.25f,-1,.85f,0,.72f);path.cubicTo(1,.85f,1.35f,-.25f,0,-1);path.close();c.drawPath(path,p);
                p.setColor(0xffd5c997);p.setStrokeWidth(.09f);c.drawLine(0,-.65f,0,.66f,p);p.setColor(color);c.drawRect(-.08f,.65f,.08f,1,p);break;
            case EICHEL:
                c.drawOval(-.62f,-.54f,.62f,.95f,p);p.setColor(0xff433623);c.drawRoundRect(-.78f,-.72f,.78f,-.15f,.23f,.23f,p);c.drawRoundRect(-.09f,-1,.09f,-.66f,.06f,.06f,p);break;
            case SCHELLEN:
                c.drawCircle(0,0,.78f,p);p.setColor(0xffe2b85b);c.drawCircle(-.24f,-.25f,.19f,p);p.setColor(0xff65451f);p.setStrokeWidth(.13f);c.drawLine(-.62f,.32f,.62f,.32f,p);c.drawCircle(0,.52f,.13f,p);c.drawRoundRect(-.17f,-1,.17f,-.68f,.08f,.08f,p);break;
        }
        c.restore();
    }
}

