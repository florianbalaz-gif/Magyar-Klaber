package de.balaz.klaber;
import android.graphics.*;
import de.balaz.klaber.KlaberRules.*;

final class KlaberCardArt {
 private static android.graphics.Bitmap[] courts;
 static void init(android.content.Context ctx){
  if(courts!=null)return;
  int[] ids={R.drawable.court_0,R.drawable.court_1,R.drawable.court_2,R.drawable.court_3};
  courts=new android.graphics.Bitmap[4];
  for(int i=0;i<4;i++)courts[i]=android.graphics.BitmapFactory.decodeResource(ctx.getResources(),ids[i]);
 }
 private static final String[] RANK={"7","8","9","10","U","O","K","A"};
 private static final int[] INK={0xff754327,0xff216348,0xff956019,0xffa52c3b};
 static void draw(Canvas c,RectF r,Card card,boolean enabled){
  Paint p=new Paint(3);float w=r.width(),h=r.height(),rad=w*.07f;
  p.setColor(0x66000000);c.drawRoundRect(new RectF(r.left+2,r.top+3,r.right+2,r.bottom+3),rad,rad,p);
  p.setColor(0xffffffff); // Reset shadow alpha before painting the paper.
  p.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,0xfffff9e8,0xffe6d3aa,Shader.TileMode.CLAMP));c.drawRoundRect(r,rad,rad,p);p.setShader(null);
  p.setColor(0xff9f783b);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,w*.018f));c.drawRoundRect(r,rad,rad,p);
  RectF frame=new RectF(r.left+w*.065f,r.top+h*.035f,r.right-w*.065f,r.bottom-h*.035f);
  p.setStrokeWidth(w*.012f);c.drawRoundRect(frame,rad*.6f,rad*.6f,p);p.setStyle(Paint.Style.FILL);
  int color=INK[card.suit.ordinal()],rank=card.rank.ordinal();
  if(rank>=4 && rank<=6 && courts!=null && courts[card.suit.ordinal()]!=null){
   c.save();Path clip=new Path();clip.addRoundRect(r,rad,rad,Path.Direction.CW);c.clipPath(clip);
   p.setColor(0xffffffff);p.setStyle(Paint.Style.FILL);p.setFilterBitmap(true);
   c.drawBitmap(courts[card.suit.ordinal()],null,r,p);
   p.setColor(0xffffedc9);
   c.drawRect(r.left,r.top,r.left+w*.24f,r.top+h*.26f,p);
   c.drawRect(r.right-w*.24f,r.bottom-h*.26f,r.right,r.bottom,p);
   c.restore();
  }else if(rank==7){
   symbol(c,p,card.suit,r.centerX(),r.centerY(),w*.29f,color);
  }else{
   int count=rank+7;
   int rows=count<=8?4:5;
   for(int row=0;row<rows;row++){
    float y=r.top+h*(.22f+.56f*row/(rows-1));
    float size=w*(rows==5?.11f:.135f);
    if(!(count%2==1 && row==rows-1)){
     symbol(c,p,card.suit,r.left+w*.33f,y,size,color);
     symbol(c,p,card.suit,r.left+w*.67f,y,size,color);
    }
   }
   if(count%2==1)symbol(c,p,card.suit,r.centerX(),r.top+h*.5f,w*.105f,color);
  }
  p.setColor(color);p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextSize(w*.23f);p.setTextAlign(Paint.Align.LEFT);
  c.drawText(RANK[rank],r.left+w*.08f,r.top+h*.17f,p);
  symbol(c,p,card.suit,r.left+w*.145f,r.top+h*.235f,w*.072f,color);
  c.save();c.rotate(180,r.centerX(),r.centerY());p.setColor(color);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(w*.23f);
  c.drawText(RANK[rank],r.left+w*.08f,r.top+h*.17f,p);
  symbol(c,p,card.suit,r.left+w*.145f,r.top+h*.235f,w*.072f,color);c.restore();
  // Keep the printed paper opaque during bidding and when waiting.
 }
    private static void symbol(Canvas c,Paint p,Suit suit,float x,float y,float s,int color){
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

