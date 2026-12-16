package de.balaz.klaber;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.view.Gravity;
import java.util.*;
import de.balaz.klaber.KlaberRules.*;
public class MainActivity extends Activity {
 KlaberAuth account; KlaberLobby lobby; LinearLayout root; KlaberDeal deal; KlaberBidding bidding; Suit trump;
 List<List<Card>> hands=new ArrayList<>(); List<Card> played=new ArrayList<>();
 KlaberTrick trick; int leader,round; KlaberKontra kontra; int[] meldPoints=new int[2]; boolean[] bellaEligible=new boolean[4],bellaCalled=new boolean[4]; int[] bellaPoints=new int[2]; int[] score=new int[2];
 String[] suits={"Eichel","Blatt","Schellen","Herz"}, ranks={"7","8","9","10","Unter","Ober","König","Ass"};
 public void onCreate(Bundle b){super.onCreate(b);account=new KlaberAuth(this);base();label("MAGYAR KLÁBER");label("Suche nach Updates …");StartupUpdate.check(this,()->menu());}
 void base(){root=new LinearLayout(this);root.setOrientation(1);root.setPadding(16,24,16,16);root.setBackgroundColor(0xff103c32);setContentView(root);if(android.os.Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets z=i.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(16,24+z.top,16,16+z.bottom);return i;});}
 void label(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(0xfff4dfae);t.setTextSize(18);t.setGravity(Gravity.CENTER);root.addView(t);}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);root.addView(b);b.setOnClickListener(v->r.run());}
 String name(Card c){return suits[c.suit.ordinal()]+" "+ranks[c.rank.ordinal()];}
 void menu(){if(lobby!=null){lobby.close();lobby=null;}base();label("MAGYAR KLÁBER");root.addView(new KlaberTableView(this),new LinearLayout.LayoutParams(-1,0,1));if(account.user()!=null){String n=account.user().getDisplayName();label("Angemeldet: "+(n==null?"Google-Konto":n));button("Online spielen",()->{lobby=new KlaberLobby(this);lobby.open();});button("Abmelden",()->account.logout(this::menu));}else{button("Mit Google anmelden",()->account.login(this::menu));if(!account.configured())label("Google-Anmeldung benötigt Firebase-Konfiguration");}button("Mit 3 KI spielen",()->start());label("V1.3 · Offline-Spiel und Online-Lobby");}
 @Override public void onBackPressed(){if(lobby!=null){lobby.back();}else super.onBackPressed();}
 @Override protected void onDestroy(){if(lobby!=null)lobby.close();super.onDestroy();}
 void start(){deal=new KlaberDeal(new Random());deal.initial(0);bidding=new KlaberBidding(0);score=new int[2];round=0;bidScreen();}
 void bidScreen(){while(!bidding.finished()&&bidding.currentPlayer()!=0){int p=bidding.currentPlayer();bidding.bid(p,KlaberAI.bid(deal.hand(p),bidding.highestBid()));}
 if(bidding.finished()){if(bidding.redeal()){base();label("Alle passen");button("Neu geben",()->start());return;}trump=bidding.trump();kontra=new KlaberKontra(bidding.winner()%2);deal.finish(0);hands.clear();for(int p=0;p<4;p++){List<Card> h=deal.hand(p);KlaberDeal.sort(h,trump);hands.add(h);}List<Meld> a=new ArrayList<>(),b=new ArrayList<>();for(int p=0;p<4;p++)(p%2==0?a:b).addAll(KlaberMelds.detect(hands.get(p)));meldPoints=KlaberRules.meldScores(a,b,Comparator.comparingInt(x->x==trump?4:x.ordinal()));bellaPoints=new int[2];bellaCalled=new boolean[4];for(int p=0;p<4;p++)bellaEligible[p]=KlaberMelds.hasBella(hands.get(p),trump);leader=0;newTrick();table("Meldungen: "+meldPoints[0]+" : "+meldPoints[1]);return;}
 base();label("Reizen · "+bidding.highestBid());for(Card c:deal.hand(0))label(name(c));for(int i=bidding.highestBid()+1;i<=4;i++){final int k=i;button(i+" · "+suits[i-1],()->{bidding.bid(0,k);bidScreen();});}button("Passen",()->{bidding.bid(0,0);bidScreen();});}
 void newTrick(){played.clear();trick=new KlaberTrick(leader,trump);}
 void callBella(int p){if(bellaEligible[p]&&!bellaCalled[p]){bellaCalled[p]=true;bellaPoints[p%2]+=20;}} void play(int p,Card c){trick.play(p,c,hands.get(p));played.add(c);if(p!=0&&c.suit==trump&&(c.rank==Rank.KING||c.rank==Rank.OBER))callBella(p);}
 void ai(){while(!trick.complete()&&trick.next()!=0){int p=trick.next();play(p,KlaberAI.choose(hands.get(p),played,leader,p,trump));}}
 void table(String msg){base();label("Trumpf: "+suits[trump.ordinal()]+" · "+score[0]+" : "+score[1]);label(msg);label("Spielwert ×"+kontra.multiplier());if(round==8){label("Meldungen: "+meldPoints[0]+" : "+meldPoints[1]);label("Endstand: "+kontra.apply(score[0]+meldPoints[0]+bellaPoints[0])+" : "+kontra.apply(score[1]+meldPoints[1]+bellaPoints[1]));label("Runde beendet");button("Neue Runde",()->start());return;}ai();if(kontra.canCall(0))button(new String[]{"KONTRA","REKONTRA","SUBKONTRA","HIRSCHKONTRA"}[kontra.level()],()->{String call=kontra.call(0);table(call);});root.addView(new KlaberTableView(this),new LinearLayout.LayoutParams(-1,0,1));for(Card c:played)label(name(c));if(bellaEligible[0]&&!bellaCalled[0])button("BELLA!",()->{callBella(0);table("Bella · 20 Punkte");});List<Card> legal=KlaberRules.legalCards(hands.get(0),played.isEmpty()?null:played.get(0).suit,trump);root.addView(new KlaberHandView(this,hands.get(0),legal,c->{play(0,c);ai();int w=trick.winner();round++;score[w%2]+=trick.points()+(round==8?10:0);leader=w;newTrick();table("Stich: Spieler "+(w+1));}),new LinearLayout.LayoutParams(-1,(int)(150*getResources().getDisplayMetrics().density)));}
}
