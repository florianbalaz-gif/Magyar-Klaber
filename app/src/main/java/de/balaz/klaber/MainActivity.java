package de.balaz.klaber;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.graphics.Color;
import android.view.Gravity;
import java.util.*;
public class MainActivity extends Activity {
 LinearLayout root; TextView status; ArrayList<ArrayList<Card>> hands=new ArrayList<>(); int trump,leader=0; int[] score=new int[2]; String[] suits={"Eichel","Blatt","Herz","Schellen"}; String[] ranks={"7","8","9","Unter","Ober","König","10","Ass"};
 class Card { int s,r; Card(int s,int r){this.s=s;this.r=r;} public String toString(){return suits[s]+" "+ranks[r];} }
 public void onCreate(Bundle b){super.onCreate(b);base();label("MAGYAR KLÁBER");label("Suche nach Updates …");StartupUpdate.check(this,()->menu());}
 void base(){root=new LinearLayout(this);root.setOrientation(1);root.setPadding(24,32,24,24);if(android.os.Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets z=i.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(24,32+z.top,24,24+z.bottom);return i;});root.setBackgroundColor(0xff103c32);setContentView(root);}
 void label(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(0xfff4dfae);t.setTextSize(20);t.setGravity(Gravity.CENTER);root.addView(t);}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);root.addView(b);b.setOnClickListener(v->r.run());}
 void menu(){base();label("MAGYAR KLÁBER");label("V1 · Offline-Entwicklungsprototyp");button("Trainingsrunde mit 3 KI",()->deal());label("Online und vollständige Melderegeln noch nicht verfügbar");}
 void deal(){hands.clear();score=new int[2];leader=0;ArrayList<Card>d=new ArrayList<>();for(int s=0;s<4;s++)for(int r=0;r<8;r++)d.add(new Card(s,r));Collections.shuffle(d);for(int p=0;p<4;p++)hands.add(new ArrayList<>(d.subList(p*8,p*8+8)));base();label("Trumpf für Trainingsrunde wählen");for(int s=0;s<4;s++){final int k=s;button(suits[s],()->{trump=k;table("");});}}
 int strength(Card c){return c.s==trump?new int[]{0,1,6,7,2,3,4,5}[c.r]:c.r;}
 int points(Card c){return c.s==trump?new int[]{0,0,14,20,3,4,10,11}[c.r]:new int[]{0,0,0,2,3,4,10,11}[c.r];}
 boolean beats(Card a,Card b){return a.s==b.s?strength(a)>strength(b):a.s==trump;}
 ArrayList<Card> legal(int p,int suit){ArrayList<Card> h=hands.get(p),l=new ArrayList<>();for(Card c:h)if(c.s==suit)l.add(c);if(l.isEmpty()&&suit>=0)for(Card c:h)if(c.s==trump)l.add(c);return l.isEmpty()?new ArrayList<>(h):l;}
 ArrayList<Card> trick=new ArrayList<>();ArrayList<Integer> players=new ArrayList<>();
 void table(String msg){base();label("Trumpf: "+suits[trump]+" | "+score[0]+" : "+score[1]);label(msg);if(hands.get(0).isEmpty()){label("Trainingsrunde beendet");button("Neue Runde",()->{trick.clear();players.clear();deal();});return;}while((leader+trick.size())%4!=0){int p=(leader+trick.size())%4;play(p,legal(p,trick.isEmpty()?-1:trick.get(0).s).get(0));}for(Card c:trick)label(c.toString());ScrollView scroll=new ScrollView(this);LinearLayout cards=new LinearLayout(this);cards.setOrientation(1);scroll.addView(cards);root.addView(scroll);for(Card c:legal(0,trick.isEmpty()?-1:trick.get(0).s)){Button b=new Button(this);b.setText(c.toString());cards.addView(b);b.setOnClickListener(v->{play(0,c);while(trick.size()<4){int p=(leader+trick.size())%4;play(p,legal(p,trick.get(0).s).get(0));}int w=0,total=0;String result="";for(int i=0;i<4;i++){if(beats(trick.get(i),trick.get(w)))w=i;total+=points(trick.get(i));result+=trick.get(i)+" · ";}leader=players.get(w);score[leader%2]+=total+(hands.get(0).isEmpty()?10:0);trick.clear();players.clear();table(result+" Stich: Spieler "+(leader+1));});}}
 void play(int p,Card c){hands.get(p).remove(c);trick.add(c);players.add(p);}
}
