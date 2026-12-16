package de.balaz.klaber;
import android.graphics.*;
import de.balaz.klaber.KlaberRules.*;

final class KlaberCardArt {
    private static final String[] RANK={"7","8","9","10","U","O","K","A"};
    private static final String[] SUIT={"Eichel","Blatt","Schellen","Herz"};
    static void draw(Canvas c, RectF r, Card card, boolean enabled) {
        Paint p=new Paint(3); float w=r.width(),h=r.height(),rad=w*.08f;
        p.setColor(0x66000000);c.drawRoundRect(new RectF(r.left+2,r.top+3,r.right+2,r.bottom+3),rad,rad,p);
        p.setShader(new LinearGradient(r.left,r.top,r.right,r.bottom,0xfffff8e5,0xffe6d3a9,Shader.TileMode.CLAMP));
        c.drawRoundRect(r,rad,rad,p);p.setShader(null);
        p.setColor(0xffa98449);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,w*.018f));c.drawRoundRect(r,rad,rad,p);p.setStyle(Paint.Style.FILL);
        int color=card.suit==Suit.HERZ?0xffa32636:card.suit==Suit.BLATT?0xff276044:card.suit==Suit.SCHELLEN?0xff98651d:0xff704329;
        // Engraved inner border and corner decorations.
        p.setShader(null);p.setColor(0xfffaf0d7);
        c.drawRoundRect(new RectF(r.left+w*.025f,r.top+h*.018f,r.right-w*.025f,r.bottom-h*.018f),rad*.8f,rad*.8f,p);
        p.setColor(0xffbb9556);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,w*.012f));
        c.drawRoundRect(new RectF(r.left+w*.065f,r.top+h*.04f,r.right-w*.065f,r.bottom-h*.04f),rad*.6f,rad*.6f,p);
        p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setColor(color);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(w*.23f);
        c.drawText(RANK[card.rank.ordinal()],r.left+w*.09f,r.top+h*.19f,p);
        symbol(c,p,card.suit,r.left+w*.23f,r.top+h*.32f,w*.12f,color);
        int rank=card.rank.ordinal();
        if(rank>=4 && rank<=6){
            RectF panel=new RectF(r.left+w*.23f,r.top+h*.20f,r.right-w*.17f,r.bottom-h*.23f);
            p.setColor(0xffddc18a);c.drawRoundRect(panel,w*.06f,w*.06f,p);
            float rr=Math.min(panel.width()*.43f,panel.height()*.24f);
            KlaberTableView.portrait(c,panel.centerX(),panel.top+rr*1.12f,rr,card.suit.ordinal());
            c.save();c.rotate(180,panel.centerX(),panel.centerY());
            KlaberTableView.portrait(c,panel.centerX(),panel.top+rr*1.12f,rr,card.suit.ordinal());c.restore();
        } else {
            symbol(c,p,card.suit,r.centerX(),r.centerY()+h*.025f,w*.28f,color);
            p.setColor(0xffb99553);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w*.012f);
            c.drawOval(r.centerX()-w*.34f,r.centerY()-h*.20f,r.centerX()+w*.34f,r.centerY()+h*.24f,p);
            p.setStyle(Paint.Style.FILL);
        }
        p.setTextAlign(Paint.Align.CENTER);p.setTextSize(w*.14f);c.drawText(SUIT[card.suit.ordinal()],r.centerX(),r.bottom-h*.18f,p);
        p.setTextSize(w*.20f);p.setTextAlign(Paint.Align.RIGHT);c.drawText(RANK[card.rank.ordinal()],r.right-w*.08f,r.bottom-h*.05f,p);
        if(!enabled){p.setColor(0x77000000);c.drawRoundRect(r,rad,rad,p);}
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
