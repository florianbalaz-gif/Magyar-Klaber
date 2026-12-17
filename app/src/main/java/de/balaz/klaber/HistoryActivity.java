package de.balaz.klaber;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** The historical introduction and the family's tradition. */
public final class HistoryActivity extends Activity {
 private LinearLayout content;
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView text(String value,int size,int color,boolean serif){
  TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);
  if(serif)t.setTypeface(Typeface.create("serif",Typeface.BOLD));return t;
 }
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xff103c32);
  content=new LinearLayout(this);content.setOrientation(1);content.setPadding(dp(16),dp(16),dp(16),dp(24));
  scroll.addView(content);setContentView(scroll);
  if(android.os.Build.VERSION.SDK_INT>=30)scroll.setOnApplyWindowInsetsListener((v,insets)->{
   android.graphics.Insets z=insets.getInsets(android.view.WindowInsets.Type.systemBars());
   content.setPadding(dp(16)+z.left,dp(16)+z.top,dp(16)+z.right,dp(24)+z.bottom);return insets;});
  TextView back=text("‹  Hauptmenü",16,0xffd5a755,false);back.setMinHeight(dp(44));back.setGravity(Gravity.CENTER_VERTICAL);
  content.addView(back);back.setOnClickListener(v->finish());
  TextView title=text("Die Geschichte des Kláber",30,0xffffe2a5,true);title.setGravity(Gravity.CENTER);title.setPadding(0,dp(12),0,dp(6));content.addView(title);
  TextView subtitle=text("Von den Kaffeehäusern Ungarns bis an den Spieltisch unserer Familie.",16,0xffd8d1b4,false);
  subtitle.setGravity(Gravity.CENTER);content.addView(subtitle);
  section("Die Herkunft","Kláber gehört zur europäischen Jass-Familie. Ein Vorläufer war Klaberjass, das in Ungarn unter Namen wie Kaláber und Kalabriász bekannt wurde. Um 1900 vermischten sich verwandte Varianten mit Elementen des Tarockspiels.");
  section("In den Kaffeehäusern","In ungarischen Kaffeehäusern, Clubs und Wirtshäusern gehörte Kartenspielen zum gesellschaftlichen Leben. Schon 1898 wurde beschrieben, wie verbreitet Kaláber in diesen Lokalen war. Am Tisch zählten gutes Gedächtnis, Aufmerksamkeit und das Zusammenspiel mit dem Partner.");
  section("Die Tradition in Doroszló","Im ungarisch geprägten Ort Doroszló im heutigen Serbien wird Kláber seit Generationen gespielt. Vier Spieler bilden zwei Teams. Manche Spieltische besitzen eingebaute Schiefertafeln, auf denen die Punkte mit Kreide notiert werden.");
  section("Unsere Familie · Bis heute lebendig","In meiner Familie wird Kláber bis heute in Teilen Serbiens gespielt. Auch heute in Deutschland spielen wir weiter. Die Karten und die gemeinsamen Runden verbinden unsere Familie über Ländergrenzen hinweg.");
  TextView mark=text("BALAZ  ·  Magyar Kláber",13,0xffd5a755,true);mark.setGravity(Gravity.CENTER);mark.setPadding(0,dp(16),0,0);content.addView(mark);
 }
 private void section(String title,String body){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(14),dp(12),dp(14),dp(14));
  GradientDrawable bg=new GradientDrawable();bg.setColor(0xff194a39);bg.setCornerRadius(dp(16));bg.setStroke(dp(1),0xffa98e51);box.setBackground(bg);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);content.addView(box,lp);
  box.addView(text(title,20,0xffffe2a5,true));
  TextView b=text(body,16,0xffd8d1b4,false);b.setLineSpacing(dp(2),1);b.setPadding(0,dp(6),0,0);box.addView(b);
 }
}
