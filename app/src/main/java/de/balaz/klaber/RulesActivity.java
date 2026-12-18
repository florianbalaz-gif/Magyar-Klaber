package de.balaz.klaber;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import de.balaz.klaber.KlaberRules.*;

/** The rules displayed here follow the same ranks and points as the game engine. */
public final class RulesActivity extends Activity {
 private static final int BG=0xff103c32, PANEL=0xff194a39, GOLD=0xffd5a755, CREAM=0xffffe2a5, MUTED=0xffd8d1b4;
 private LinearLayout content;
 private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle state){
  super.onCreate(state);KlaberCardArt.init(this);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
  content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(16),dp(16),dp(16),dp(24));scroll.addView(content);setContentView(scroll);
  if(android.os.Build.VERSION.SDK_INT>=30)scroll.setOnApplyWindowInsetsListener((v,insets)->{
   android.graphics.Insets z=insets.getInsets(android.view.WindowInsets.Type.systemBars());
   content.setPadding(dp(16)+z.left,dp(16)+z.top,dp(16)+z.right,dp(24)+z.bottom);return insets;});
  TextView back=text("‹  Hauptmenü",16,GOLD,false);back.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
  back.setPadding(dp(8),0,0,0);back.setMinHeight(dp(44));content.addView(back);back.setOnClickListener(v->finish());
  content.addView(new Crest(this),new LinearLayout.LayoutParams(-1,dp(122)));
  section("01","Tisch & Ziel","Vier Spieler bilden zwei Teams. Die Partner sitzen sich gegenüber. Gespielt wird mit 32 Karten in Eichel, Blatt, Schellen und Herz. Jedes Team sammelt Stichpunkte und gültige Meldungen.");
  section("02","Reizen","Zuerst erhält jeder fünf Karten. Reihum kann jeder passen oder eine höhere Farbe reizen. Die Reihenfolge der Gebote lautet 1 Eichel, 2 Blatt, 3 Schellen, 4 Herz. Das höchste Gebot bestimmt Trumpf. Passen alle, wird neu gegeben. Danach erhält jeder drei weitere Karten.");
  LinearLayout normal=section("03","Normale Karten","Ohne Trumpf gilt diese Reihenfolge von stark nach schwach. Die Punkte stehen unter jeder Karte.");
  rankGrid(normal,false);
  LinearLayout trump=section("04","Trumpfkarten","Trumpf hat eine eigene Rangfolge. Der Trumpf-Ober ist die stärkste Karte und zählt allein 20 Punkte.");
  rankGrid(trump,true);
  section("05","Stiche spielen","Der erste Spieler legt eine Karte aus. Alle müssen die ausgespielte Farbe bedienen, wenn sie sie besitzen. Fehlt diese Farbe, muss vorhandener Trumpf gespielt werden. Fehlt auch Trumpf, darf eine andere Karte gelegt werden. Der stärkste Trumpf gewinnt. Ohne Trumpf gewinnt die höchste Karte der ausgespielten Farbe. Der Gewinner spielt den nächsten Stich aus.");
  section("06","Terz, Quart & Quint","Eine Folge besteht aus aufeinanderfolgenden Karten derselben Farbe. Melde sie beim ersten Ausspielen. Terz (3 Karten) zählt 20 Punkte, Quart (4) 50 Punkte, Quint und längere Folgen 100 Punkte. Das Team mit der höchsten Meldung erhält die Punkte seiner gemeldeten Folgen. Bei gleicher Länge entscheidet die höhere Folge. Sind Länge und Höhe gleich, gewinnt nur eine Folge in Trumpf. Gibt es keinen Trumpf-Vorteil, erhalten beide Teams keine Meldungspunkte. Die tatsächlich gemeldeten Karten und der Grund der Entscheidung werden allen Spielern angezeigt.");
  section("07","Bella","Wer König und Ober der Trumpffarbe besitzt, kann Bella ausrufen. Bella bringt 20 Punkte und kann während der Runde gemeldet werden.");
  section("08","Kontra","Das gegnerische Team kann Kontra rufen. Danach können die Teams abwechselnd Rekontra, Subkontra und Hirschkontra rufen. Der Spielwert steigt auf ×2, ×4, ×8 und ×16.");
  section("09","Abrechnung","Jeder Stich bringt die Punkte seiner Karten. Der letzte Stich zählt zusätzlich 10 Punkte. Anschließend werden Stichpunkte, gültige Meldungen und Bella addiert und mit dem Spielwert multipliziert.");
  TextView mark=text("BALAZ  ·  Magyar Kláber",13,GOLD,true);mark.setGravity(Gravity.CENTER);mark.setPadding(0,dp(12),0,0);content.addView(mark);
 }
 private TextView text(String s,int size,int color,boolean serif){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
  if(serif)t.setTypeface(Typeface.create("serif",Typeface.BOLD));return t;
 }
 private GradientDrawable panel(int color,int radius){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));g.setStroke(dp(1),GOLD);return g;
 }
 private LinearLayout section(String number,String title,String body){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(14),dp(12),dp(14),dp(14));box.setBackground(panel(PANEL,16));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);content.addView(box,lp);
  TextView h=text(number+"   "+title,20,CREAM,true);box.addView(h);
  TextView b=text(body,16,MUTED,false);b.setLineSpacing(dp(2),1);b.setPadding(0,dp(6),0,0);box.addView(b);return box;
 }
 private void rankGrid(LinearLayout box,boolean trump){
  Rank[] ranks=trump?new Rank[]{Rank.OBER,Rank.NINE,Rank.ACE,Rank.TEN,Rank.KING,Rank.UNDER,Rank.EIGHT,Rank.SEVEN}
   :new Rank[]{Rank.ACE,Rank.TEN,Rank.KING,Rank.OBER,Rank.UNDER,Rank.NINE,Rank.EIGHT,Rank.SEVEN};
  String[] names={"7","8","9","10","Unter","Ober","König","Ass"};
  LinearLayout row=null;
  for(int i=0;i<ranks.length;i++){
   if(i%4==0){row=new LinearLayout(this);row.setPadding(0,dp(8),0,0);box.addView(row);}
   LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setGravity(Gravity.CENTER);
   row.addView(tile,new LinearLayout.LayoutParams(0,-2,1));
   Rank r=ranks[i];Suit suit=trump?Suit.HERZ:Suit.EICHEL;
   tile.addView(new MiniCard(this,new Card(suit,r)),new LinearLayout.LayoutParams(dp(42),dp(62)));
   TextView name=text((i+1)+". "+names[r.ordinal()],13,CREAM,true);name.setGravity(Gravity.CENTER);tile.addView(name);
   TextView pts=text(KlaberRules.cardPoints(new Card(suit,r),trump?suit:Suit.HERZ)+" Pkt.",12,MUTED,false);pts.setGravity(Gravity.CENTER);tile.addView(pts);
  }
 }
 private static final class MiniCard extends View {
  private final Card card;MiniCard(Activity a,Card c){super(a);card=c;}
  @Override protected void onDraw(Canvas c){float m=getWidth()*.04f;KlaberCardArt.draw(c,new RectF(m,m,getWidth()-m,getHeight()-m),card,true);}
 }
 private static final class Crest extends View {
  private final Paint p=new Paint(3);
  Crest(Activity a){super(a);setContentDescription("Magyar Kláber · Spielregeln");}
  @Override protected void onDraw(Canvas c){
   float w=getWidth(),h=getHeight(),cx=w/2,cy=h*.34f;
   p.setShader(new LinearGradient(0,0,w,h,0xff264f39,0xff0d3024,Shader.TileMode.CLAMP));
   c.drawRoundRect(new RectF(1,1,w-1,h-1),18,18,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(0xffd5a755);
   c.drawRoundRect(new RectF(2,2,w-2,h-2),18,18,p);p.setStyle(Paint.Style.FILL);
   int[] flag={0xffb5383c,0xfff5e8cf,0xff34754d};float unit=h*.045f;
   for(int i=0;i<3;i++){p.setColor(flag[i]);c.drawRect(w*.35f,h*.77f+i*unit,w*.65f,h*.77f+(i+1)*unit,p);}
   p.setColor(0xffd5a755);
   for(int i=0;i<12;i++){double a=i*Math.PI/6;float x=cx+(float)Math.cos(a)*h*.16f,y=cy+(float)Math.sin(a)*h*.16f;
    c.drawCircle(x,y,2.4f,p);}
   KlaberCardArt.symbol(c,p,Suit.SCHELLEN,cx,cy,h*.095f,0xffe6bc62);
   p.setColor(0xffffe2a5);p.setTypeface(Typeface.create("serif",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(Math.min(w/14,h*.19f));
   c.drawText("MAGYAR KLÁBER",cx,h*.67f,p);
   p.setStrokeWidth(1.5f);p.setColor(0xffd5a755);c.drawLine(w*.10f,cy,w*.36f,cy,p);c.drawLine(w*.64f,cy,w*.90f,cy,p);
  }
 }
}
