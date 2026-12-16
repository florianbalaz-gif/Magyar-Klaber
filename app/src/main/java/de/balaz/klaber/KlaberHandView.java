package de.balaz.klaber;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;
import de.balaz.klaber.KlaberRules.*;
public final class KlaberHandView extends View {
 public interface Listener {void play(Card card);}
 private final Paint p=new Paint(3);
 private final List<Card> cards;
 private final List<Card> legal;
 private final Listener listener;
 private final List<RectF> bounds=new ArrayList<>();
 private final List<Float> angles=new ArrayList<>();
 private static final String[] SUITS={"Eichel","Blatt","Schellen","Herz"}, RANKS={"7","8","9","10","U","O","K","A"};
 public KlaberHandView(Context context,List<Card> cards,List<Card> legal,Listener listener){super(context);this.cards=new ArrayList<>(cards);this.legal=new ArrayList<>(legal);this.listener=listener;setContentDescription("Handkarten");}
 @Override protected void onDraw(Canvas canvas){
 super.onDraw(canvas);bounds.clear();angles.clear();int n=cards.size();if(n==0)return;
 float w=getWidth(),h=getHeight(),ch=h*.76f,cw=Math.min(ch*.65f,w*.28f),step=n==1?0:Math.min(cw*.72f,(w-cw-16)/(n-1));float start=(w-cw-step*(n-1))/2;
 for(int i=0;i<n;i++){Card card=cards.get(i);float offset=i-(n-1)/2f,angle=offset*3.5f,y=h*.07f+Math.abs(offset)*h*.025f;
 RectF r=new RectF(start+i*step,y,start+i*step+cw,y+ch);bounds.add(r);angles.add(angle);
 canvas.save();canvas.rotate(angle,r.centerX(),r.centerY());
 p.setColor(0xff171713);canvas.drawRoundRect(new RectF(r.left+2,r.top+3,r.right+2,r.bottom+3),7,7,p);
 p.setColor(0xfff6e8c9);canvas.drawRoundRect(r,7,7,p);
 p.setColor(0xffae8846);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);canvas.drawRoundRect(r,7,7,p);p.setStyle(Paint.Style.FILL);
 p.setColor(card.suit==Suit.HERZ?0xffa52530:0xff25432b);p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(cw*.32f);canvas.drawText(RANKS[card.rank.ordinal()],r.centerX(),r.top+ch*.29f,p);
 p.setTextSize(cw*.17f);canvas.drawText(SUITS[card.suit.ordinal()],r.centerX(),r.top+ch*.60f,p);
 if(!legal.contains(card)){p.setColor(0x99000000);canvas.drawRoundRect(r,7,7,p);}
 canvas.restore();
 }}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN)return true;if(e.getAction()!=MotionEvent.ACTION_UP)return true;for(int i=bounds.size()-1;i>=0;i--){RectF r=bounds.get(i);Matrix m=new Matrix();m.setRotate(-angles.get(i),r.centerX(),r.centerY());float[] xy={e.getX(),e.getY()};m.mapPoints(xy);if(r.contains(xy[0],xy[1])){if(legal.contains(cards.get(i))){performClick();listener.play(cards.get(i));}return true;}}return true;}
 @Override public boolean performClick(){super.performClick();return true;}
}
