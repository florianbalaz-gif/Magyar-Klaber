package de.balaz.klaber;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
import android.view.Gravity;
import java.util.*;
import de.balaz.klaber.KlaberRules.*;
public class MainActivity extends Activity {
 final android.os.Handler gameHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 private KlaberMusic music;
 private KlaberPremiumView premium;
 private OnlineGame premiumGame;
 private long roundKey;
 private Integer premiumReaction;
 private void closePremium(){if(premium!=null){premium.dispose();premium=null;}premiumGame=null;}
 private void refreshPremium(){
  if(premium==null||premiumGame==null)return;
  Map<String,Object> o=new HashMap<>();o.put("view",premiumGame.view(0));o.put("my",0);o.put("key",String.valueOf(roundKey));o.put("names",Arrays.asList("Du","KI 1","Partner","KI 2"));o.put("restart",true);o.put("characters",Arrays.asList(KlaberCharacters.local(this),1,2,0));
  String[] emojis={"😂","👍","😮","😎","👏","❤️","🍻","🖕","💩"};
  o.put("reactions",Arrays.asList(premiumReaction==null?null:emojis[premiumReaction],null,null,null));premium.update(o);
 }
 private GameAudio audio;
 private Card animatedCard; private boolean dealShown;
 private int callSeat=-1;private String callText="";private long callUntil;
 boolean musicEnabled=true, musicResumed=false;
 private void syncMusic(){if(premium!=null){music.stop();return;}if(musicResumed){float v=GameAudio.volume(this,"music");music.volume(v);if(v>0)music.start();else music.stop();}else music.stop();}
 final android.os.Handler onlineHandler=new android.os.Handler(android.os.Looper.getMainLooper());
 TextView mainOnlineCount;
 final Runnable mainPresence=new Runnable(){public void run(){
  if(account==null||account.user()==null||account.user().isAnonymous())return;
  String id=account.user().getUid();
  com.google.firebase.firestore.FirebaseFirestore db=com.google.firebase.firestore.FirebaseFirestore.getInstance();
  db.collection("klaberProfiles").document(id).update("lastSeen",com.google.firebase.firestore.FieldValue.serverTimestamp())
   .addOnSuccessListener(v->{
    if(mainOnlineCount==null)return;
    db.collection("klaberProfiles").whereGreaterThanOrEqualTo("lastSeen",
     new com.google.firebase.Timestamp(new Date(System.currentTimeMillis()-InvitePolicy.OFFLINE_MS)))
     .count().get(com.google.firebase.firestore.AggregateSource.SERVER)
     .addOnSuccessListener(s->{if(mainOnlineCount!=null)mainOnlineCount.setText("● "+s.getCount()+" online · Spieler einladen");})
     .addOnFailureListener(e->{if(mainOnlineCount!=null)mainOnlineCount.setText("Online · –");});
   }).addOnFailureListener(e->{if(mainOnlineCount!=null)mainOnlineCount.setText("Online · –");});
  onlineHandler.postDelayed(this,InvitePolicy.HEARTBEAT_MS);
 }};
 @Override protected void onResume(){super.onResume();musicResumed=true;syncMusic();if(premium!=null)premium.resumeGame();onlineHandler.removeCallbacks(mainPresence);onlineHandler.post(mainPresence);}
 @Override protected void onPause(){onlineHandler.removeCallbacks(mainPresence);musicResumed=false;music.stop();if(premium!=null)premium.pauseGame();super.onPause();}
 private void settings(){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(32,16,32,8);
  addVolume(box,"Musik","music");addVolume(box,"SFX · Sprache und Spieleffekte","sfx");
  Button mute=new Button(this);mute.setText("Alles stummschalten");box.addView(mute);mute.setOnClickListener(v->{GameAudio.prefs(this).edit().putFloat("music",0).putFloat("sfx",0).apply();music.stop();audio.stopSpeech();for(int i=0;i<box.getChildCount();i++)if(box.getChildAt(i) instanceof SeekBar)((SeekBar)box.getChildAt(i)).setProgress(0);});
  Button character=new Button(this);character.setText("Tischcharakter für KI-Spiel auswählen");box.addView(character);character.setOnClickListener(v->KlaberCharacters.choose(this,KlaberCharacters.local(this),i->KlaberCharacters.saveLocal(this,i)));
  Switch mobile=new Switch(this);mobile.setText("Updates über mobile Daten");mobile.setChecked(StartupUpdate.mobileAllowed(this));box.addView(mobile);
  mobile.setOnCheckedChangeListener((b,on)->getSharedPreferences("updates",MODE_PRIVATE).edit().putBoolean("mobileAllowed",on).apply());
  if(account.user()!=null){Button profile=new Button(this);profile.setText("Spielerprofil");box.addView(profile);
   profile.setOnClickListener(v->startActivity(new android.content.Intent(this,KlaberOnlineActivity.class).putExtra("profile",true)));}
  android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this).setTitle("Einstellungen").setView(box)
   .setNegativeButton("Fertig",null).setPositiveButton("Updates prüfen",(d,w)->StartupUpdate.check(this,()->{},true)).create();dialog.show();
 }
 private void addVolume(LinearLayout box,String title,String key){
  TextView label=new TextView(this);label.setText(title);box.addView(label);
  SeekBar slider=new SeekBar(this);slider.setContentDescription(title);slider.setMax(100);
  slider.setProgress(Math.round(GameAudio.volume(this,key)*100));box.addView(slider);
  slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar s,int value,boolean user){if(user){
    float v=value/100f;GameAudio.prefs(MainActivity.this).edit().putFloat(key,v).apply();
    if(key.equals("music")){music.volume(v);syncMusic();}}}
   public void onStartTrackingTouch(SeekBar s){} public void onStopTrackingTouch(SeekBar s){}
  });
 }
 boolean sound=true,gameActive=false,bidWaiting=false;
 List<List<Meld>> availableMelds=new ArrayList<>(),calledMelds=new ArrayList<>();
 boolean[] meldCalled=new boolean[4];
 String lastBid="",notice="";
 KlaberAuth account; KlaberLobby lobby; LinearLayout root; KlaberDeal deal; KlaberBidding bidding; Suit trump;
 List<List<Card>> hands=new ArrayList<>(); List<Card> played=new ArrayList<>();
 KlaberTrick trick; int leader,round; KlaberKontra kontra; int[] meldPoints=new int[2]; boolean[] bellaEligible=new boolean[4],bellaCalled=new boolean[4]; int[] bellaPoints=new int[2]; int[] score=new int[2];
 String[] suits={"Eichel","Blatt","Schellen","Herz"}, ranks={"7","8","9","10","Unter","Ober","König","Ass"};
 public void onCreate(Bundle b){super.onCreate(b);music=new KlaberMusic(this);audio=new GameAudio(this);KlaberCardArt.init(this);musicEnabled=getPreferences(0).getBoolean("musicEnabled",true);sound=getPreferences(0).getBoolean("sound",true);account=new KlaberAuth(this);base();label("MAGYAR KLÁBER");label("Suche nach Updates …");StartupUpdate.check(this,()->menu());}
 void base(){root=new LinearLayout(this);root.setOrientation(1);root.setPadding(16,24,16,16);root.setBackgroundColor(0xff103c32);setContentView(root);if(android.os.Build.VERSION.SDK_INT>=30)root.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets z=i.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(16,24+z.top,16,16+z.bottom);return i;});}
 void scrollableBase(){
  base();
  android.view.ViewGroup parent=(android.view.ViewGroup)root.getParent();
  if(parent!=null)parent.removeView(root);
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff103c32);
  scroll.addView(root);setContentView(scroll);
 }
 void signature(){
  TextView mark=new TextView(this);mark.setText("BALAZ");mark.setGravity(Gravity.CENTER);
  mark.setTextSize(11);mark.setTextColor(0xffb79d69);mark.setLetterSpacing(.18f);
  mark.setTypeface(android.graphics.Typeface.create("serif",android.graphics.Typeface.ITALIC));
  mark.setPadding(0,(int)(6*getResources().getDisplayMetrics().density),0,0);root.addView(mark);
 }
 void label(String s){KlaberGameLayout.label(root,s);}
 void button(String s,Runnable r){KlaberGameLayout.button(root,s,r);}
 void gameBase(){root=new KlaberGameLayout(this);setContentView(root);}
 String name(Card c){return suits[c.suit.ordinal()]+" "+ranks[c.rank.ordinal()];}
 void menu(){
  gameActive=false;closePremium();music.stage(0);syncMusic();gameHandler.removeCallbacksAndMessages(null);if(lobby!=null){lobby.close();lobby=null;}
  scrollableBase();label("MAGYAR KLÁBER");
  root.addView(new KlaberTableView(this),new LinearLayout.LayoutParams(-1,(int)(160*getResources().getDisplayMetrics().density)));
  if(account.user()!=null){
   mainOnlineCount=new TextView(this);mainOnlineCount.setTextColor(0xfff4dfae);mainOnlineCount.setGravity(Gravity.CENTER);
   mainOnlineCount.setText("Online · …");mainOnlineCount.setMinHeight((int)(44*getResources().getDisplayMetrics().density));root.addView(mainOnlineCount);
   mainOnlineCount.setOnClickListener(v->startActivity(new android.content.Intent(this,KlaberOnlineActivity.class).putExtra("onlinePlayers",true)));
   onlineHandler.removeCallbacks(mainPresence);onlineHandler.post(mainPresence);
   button("Online spielen",()->startActivity(new android.content.Intent(this,KlaberOnlineActivity.class)));
  }else{
   button("Mit Google anmelden",()->account.login(this::menu));
   button("Als Gast online spielen",()->startActivity(new android.content.Intent(this,KlaberOnlineActivity.class)));
   if(!account.configured())label("Google-Anmeldung benötigt Firebase-Konfiguration");
  }
  button("Mit 3 KI spielen",this::start);
  button("Spielregeln",()->startActivity(new android.content.Intent(this,RulesActivity.class)));
  button("Die Geschichte des Kláber",()->startActivity(new android.content.Intent(this,HistoryActivity.class)));
  button("Einstellungen",this::settings);
  label("V2.27.0 · Magyar Kláber");signature();
 }
 @Override public void onBackPressed(){if(lobby!=null){lobby.back();}else if(gameActive)menu();else super.onBackPressed();}
 @Override protected void onDestroy(){closePremium();music.stop();if(audio!=null)audio.close();gameHandler.removeCallbacksAndMessages(null);if(lobby!=null)lobby.close();super.onDestroy();}
 void start(){
  gameHandler.removeCallbacksAndMessages(null);closePremium();gameActive=true;music.stop();
  roundKey=new Random().nextLong();premiumGame=new OnlineGame(roundKey,new boolean[]{false,true,true,true});premiumGame.automatic();premiumReaction=null;
  premium=new KlaberPremiumView(this,new KlaberPremiumView.Actions(){
   public void send(String k,int v){try{premiumGame.action(0,k,v);premiumGame.automatic();refreshPremium();}catch(RuntimeException e){Toast.makeText(MainActivity.this,"Spielzug nicht möglich",Toast.LENGTH_SHORT).show();}}
   public void restart(){if(premiumGame!=null&&premiumGame.ended)start();}
   public void leave(){menu();}
   public void react(int i){premiumReaction=i;refreshPremium();gameHandler.postDelayed(()->{premiumReaction=null;refreshPremium();},3500);}
   public void speak(String words){audio.say(words);}
   public void stopSpeech(){audio.stopSpeech();}
  });
  setContentView(premium);refreshPremium();
 }
 String playerName(int p){return new String[]{"Du","KI 1","Partner","KI 2"}[p];}
 void announce(String words){if(audio!=null)audio.say(words);}
 void callAt(int seat,String words){callSeat=seat;callText=words;callUntil=android.os.SystemClock.uptimeMillis()+2200;}
 void decorate(KlaberTableView table){
  if(bidding!=null&&bidding.finished()&&!bidding.redeal())table.setTrump(bidding.winner(),bidding.trump());
  long left=callUntil-android.os.SystemClock.uptimeMillis();if(left>0)table.setCall(callSeat,callText,left);
 }
 String meldName(Meld m){switch(m.length){case 3:return "Terz";case 4:return "Quart";case 5:return "Quint";case 6:return "Sixt";default:return m.length+"er Folge";}}
 String meldText(List<Meld> list){List<String> names=new ArrayList<>();for(Meld m:list)names.add(meldName(m));return android.text.TextUtils.join(" · ",names);}
 void applyBid(int p,int value){bidding.bid(p,value);callAt(p,value==0?"Passe":suits[value-1]);lastBid=playerName(p)+": "+(value==0?"Passe":value+" · "+suits[value-1]);if(p!=0)announce(value==0?"Passe":suits[value-1]);bidScreen();}
 void bidScreen(){
 if(!gameActive)return;
 if(bidding.finished()){if(bidding.redeal()){base();label("Alle passen");button("Neu geben",()->start());return;}music.stage(0);trump=bidding.trump();kontra=new KlaberKontra(bidding.winner()%2);deal.finish(0);hands.clear();availableMelds.clear();calledMelds.clear();meldCalled=new boolean[4];meldPoints=new int[2];for(int p=0;p<4;p++){List<Card> h=deal.hand(p);KlaberDeal.sort(h,trump);hands.add(h);availableMelds.add(KlaberMelds.detect(h));calledMelds.add(new ArrayList<>());}bellaPoints=new int[2];bellaCalled=new boolean[4];for(int p=0;p<4;p++)bellaEligible[p]=KlaberMelds.hasBella(hands.get(p),trump);leader=0;newTrick();advance("Trumpf: "+suits[trump.ordinal()]);return;}
 gameBase();KlaberGameLayout layout=(KlaberGameLayout)root;
 KlaberTableView bidTable=new KlaberTableView(this);decorate(bidTable);bidTable.setActive(bidding.currentPlayer());
 if(!dealShown){dealShown=true;bidTable.animateDeal();}
 layout.addBidTable(bidTable);label("Reizen · "+bidding.highestBid());
 label(lastBid.isEmpty()?"Wer bietet zuerst?":lastBid);label("Am Zug: "+playerName(bidding.currentPlayer()));
 layout.addBidHand(new KlaberHandView(this,deal.hand(0),deal.hand(0),null));
 if(bidding.currentPlayer()==0){for(int i=bidding.highestBid()+1;i<=4;i++){final int k=i;button(i+" · "+suits[i-1],()->{if(bidding.currentPlayer()==0)applyBid(0,k);});}button("Passen",()->{if(bidding.currentPlayer()==0)applyBid(0,0);});}
 else{int p=bidding.currentPlayer();gameHandler.postDelayed(()->{if(gameActive&&!bidding.finished()&&bidding.currentPlayer()==p)applyBid(p,KlaberAI.bid(deal.hand(p),bidding.highestBid()));},750);}
 }
 void declare(int p,boolean yes){if(meldCalled[p])return;meldCalled[p]=true;if(yes){calledMelds.get(p).addAll(availableMelds.get(p));if(!calledMelds.get(p).isEmpty()){notice=playerName(p)+": "+meldText(calledMelds.get(p));callAt(p,meldText(calledMelds.get(p)));announce(meldText(calledMelds.get(p)));}}}
 void scoreMelds(){List<Meld> a=new ArrayList<>(),b=new ArrayList<>();for(int p=0;p<4;p++)(p%2==0?a:b).addAll(calledMelds.get(p));meldPoints=KlaberRules.meldScores(a,b,KlaberRules.meldTieBreak(trump));}
 void newTrick(){animatedCard=null;played.clear();trick=new KlaberTrick(leader,trump);}
 void callBella(int p){if(bellaEligible[p]&&!bellaCalled[p]){bellaCalled[p]=true;bellaPoints[p%2]+=20;notice=playerName(p)+": BELLA!";callAt(p,"Bella");announce("Bella");}}
 void play(int p,Card c){if(!meldCalled[p])declare(p,false);trick.play(p,c,hands.get(p));played.add(c);if(p!=0&&c.suit==trump&&(c.rank==Rank.KING||c.rank==Rank.OBER))callBella(p);}
 void advance(String msg){
 if(!gameActive)return;
 gameHandler.removeCallbacksAndMessages(null);
 if(trick.complete()){
   int w=trick.winner();if(w%2==1)audio.snap();round++;if(round==7)music.stage(2);score[w%2]+=trick.points()+(round==8?10:0);
   if(round==1)scoreMelds();
   render(playerName(w)+" gewinnt den Stich",false);
   gameHandler.postDelayed(()->{if(!gameActive)return;if(round==8){finishRound();return;}leader=w;newTrick();notice="";advance(playerName(w)+" spielt aus");},1500);
   return;
 }
 int p=trick.next();
 if(p!=0&&!meldCalled[p])declare(p,true);
 render(msg,p==0);
 if(p!=0)gameHandler.postDelayed(()->{if(!gameActive||trick.complete()||trick.next()!=p)return;play(p,KlaberAI.choose(hands.get(p),played,leader,p,trump));advance(playerName(p)+" hat gespielt");},900);
 }
 void render(String msg,boolean myTurn){
 gameBase();label("Trumpf: "+suits[trump.ordinal()]+" · "+score[0]+" : "+score[1]);label("Gewählt von: "+playerName(bidding.winner()));if(!msg.startsWith("Trumpf:"))label(msg);label("Stich "+Math.min(8,round+(trick.complete()?0:1))+"/8 · Spielwert ×"+kontra.multiplier());

 if(!trick.complete()&&kontra.canCall(0))button(new String[]{"KONTRA","REKONTRA","SUBKONTRA","HIRSCHKONTRA"}[kontra.level()],()->{if(trick.complete()||!kontra.canCall(0))return;notice=kontra.call(0)+"!";callAt(0,notice);announce(notice);render("Spielwert ×"+kontra.multiplier(),trick.next()==0);});
 KlaberTableView table=new KlaberTableView(this,played,leader);decorate(table);
 if(!trick.complete())table.setActive(trick.next());
 if(trick.complete())table.animateCollect(played,leader,trick.winner(),trick.winner()%2==1);
 else if(!played.isEmpty()&&animatedCard!=played.get(played.size()-1)){
  animatedCard=played.get(played.size()-1);table.animatePlay((leader+played.size()-1)%4);
 }
 ((KlaberGameLayout)root).addTable(table);
 if(myTurn&&!meldCalled[0]&&!availableMelds.get(0).isEmpty())button(meldText(availableMelds.get(0))+" melden",()->{declare(0,true);render("Du bist am Zug",true);});
 if(!trick.complete()&&bellaEligible[0]&&!bellaCalled[0])button("BELLA!",()->{callBella(0);render(msg,trick.next()==0);});
 List<Card> legal=myTurn?KlaberRules.legalCards(hands.get(0),played.isEmpty()?null:played.get(0).suit,trump):Collections.emptyList();
 ((KlaberGameLayout)root).addHand(new KlaberHandView(this,hands.get(0),legal,c->{if(!gameActive||trick.complete()||trick.next()!=0)return;play(0,c);advance("Du hast gespielt");}));
 }
 void finishRound(){music.stage(0);scrollableBase();int a=kontra.apply(score[0]+meldPoints[0]+bellaPoints[0]),b=kontra.apply(score[1]+meldPoints[1]+bellaPoints[1]);label(a==b?"Unentschieden":a>b?"Dein Team gewinnt!":"Gegnerisches Team gewinnt!");root.addView(new VictoryView(this,a==b?"Unentschieden":a>b?"Dein Team gewinnt!":"Gegnerteam gewinnt!"),new LinearLayout.LayoutParams(-1,(int)(150*getResources().getDisplayMetrics().density)));label("Endstand: "+a+" : "+b);label("Stichpunkte: "+score[0]+" : "+score[1]);label("Meldungen: "+meldPoints[0]+" : "+meldPoints[1]);label("Bella: "+bellaPoints[0]+" : "+bellaPoints[1]);label("Spielwert ×"+kontra.multiplier());button("Neue Runde",()->start());button("Hauptmenü",()->menu());}
}

