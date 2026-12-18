package de.balaz.klaber;

import java.util.*;
import de.balaz.klaber.KlaberRules.*;

/** Deterministic game replay. The table owner validates actions before publishing views. */
final class OnlineGame {
 final List<List<Card>> hands=new ArrayList<>();
 final List<Card> trick=new ArrayList<>(),lastTrick=new ArrayList<>();
 final List<Map<String,Object>> history=new ArrayList<>(),bidHistory=new ArrayList<>(),callHistory=new ArrayList<>();
 int lastLeader=0;
 final List<List<Meld>> melds=new ArrayList<>();
 final List<Map<String,Object>> meldHistory=new ArrayList<>();
 Map<String,Object> meldResult=null;
 final boolean[] declared=new boolean[4], bella=new boolean[4], eligible=new boolean[4];
 final int[] score=new int[2], bellaPoints=new int[2];
 int[] meldPoints=new int[2];
 final KlaberBidding bids=new KlaberBidding(0);
 final KlaberDeal deal;
 final boolean[] bots;
 KlaberTrick current;
 KlaberKontra kontra;
 Suit trump;
 int leader, tricks, lastWinner=-1;
 boolean ended, redeal;
 int callSeat=-1,callSeq=0;String callText="";
 void call(int seat,String text){callSeat=seat;callText=text;Map<String,Object> entry=new HashMap<>();entry.put("seat",seat);entry.put("text",text);entry.put("seq",++callSeq);callHistory.add(entry);}
 static String androidFreeJoin(List<String> labels){return String.join(" · ",labels);}
 static String meldLabel(int length){switch(length){case 3:return "Terz";case 4:return "Quart";case 5:return "Quint";case 6:return "Sixt";default:return length+"er Folge";}}
 OnlineGame(long seed,boolean[] bots){
  this.bots=bots.clone();deal=new KlaberDeal(new Random(seed));deal.initial(0);
 }
 static int id(Card c){return c.suit.ordinal()*8+c.rank.ordinal();}
 static Card find(List<Card> hand,int id){for(Card c:hand)if(id(c)==id)return c;throw new IllegalArgumentException("Karte fehlt");}
 void action(int p,String kind,int value){
  if(p<0||p>3||ended)throw new IllegalArgumentException("Spiel beendet");
  if(!bids.finished()){
   if(!kind.equals("B"))throw new IllegalArgumentException("Reizphase");
   bids.bid(p,value);Map<String,Object> bidEntry=new HashMap<>();bidEntry.put("seat",p);bidEntry.put("value",value);bidHistory.add(bidEntry);call(p,value==0?"Passe":value+" · "+new String[]{"Eichel","Blatt","Schellen","Herz"}[value-1]);
   if(bids.finished()){
    if(bids.redeal()){ended=true;redeal=true;return;}
    trump=bids.trump();kontra=new KlaberKontra(bids.winner()%2);deal.finish(0);
    for(int i=0;i<4;i++){List<Card> h=deal.hand(i);KlaberDeal.sort(h,trump);hands.add(h);
     melds.add(new ArrayList<>());eligible[i]=KlaberMelds.hasBella(h,trump);}
    leader=0;current=new KlaberTrick(leader,trump);
   }return;
  }
  if(kind.equals("K")){if(!kontra.canCall(p%2))throw new IllegalArgumentException();call(p,kontra.call(p%2));return;}
  if(kind.equals("E")){if(!eligible[p]||bella[p])throw new IllegalArgumentException();bella[p]=true;bellaPoints[p%2]+=20;call(p,"Bella");return;}
  if(current.next()!=p)throw new IllegalArgumentException("Nicht am Zug");
  if(kind.equals("D")){
   if(declared[p])throw new IllegalArgumentException();
   declared[p]=true;melds.get(p).addAll(KlaberMelds.detect(hands.get(p)));if(!melds.get(p).isEmpty()){List<String> labels=new ArrayList<>();for(Meld m:melds.get(p))labels.add(meldLabel(m.length));call(p,androidFreeJoin(labels));
    Map<String,Object> entry=new HashMap<>();entry.put("seat",p);List<Map<String,Object>> sequences=new ArrayList<>();
    for(Meld m:melds.get(p)){Map<String,Object> seq=new HashMap<>();seq.put("length",m.length);seq.put("high",m.high);seq.put("suit",m.suit.ordinal());seq.put("points",m.points);List<Integer> ids=new ArrayList<>();for(int r=m.high-m.length+1;r<=m.high;r++)ids.add(m.suit.ordinal()*8+r);seq.put("cards",ids);sequences.add(seq);}
    entry.put("sequences",sequences);meldHistory.add(entry);}return;
  }
  if(!kind.equals("P"))throw new IllegalArgumentException();
  declared[p]=true;
  Card c=find(hands.get(p),value);current.play(p,c,hands.get(p));trick.add(c);
  if(current.complete()){
   lastWinner=current.winner();lastLeader=leader;lastTrick.clear();lastTrick.addAll(trick);tricks++;
   int trickPoints=current.points()+(tricks==8?10:0);score[lastWinner%2]+=trickPoints;
   Map<String,Object> entry=new HashMap<>();entry.put("leader",leader);entry.put("winner",lastWinner);entry.put("points",trickPoints);
   List<Integer> ids=new ArrayList<>();for(Card card:lastTrick)ids.add(id(card));entry.put("cards",ids);history.add(entry);
   if(tricks==1){
    List<Meld> a=new ArrayList<>(),b=new ArrayList<>();
    for(int i=0;i<4;i++)(i%2==0?a:b).addAll(melds.get(i));
    meldPoints=KlaberRules.meldScores(a,b,KlaberRules.meldTieBreak(trump));
    meldResult=KlaberRules.meldResult(a,b,trump);
   }
   if(tricks==8){ended=true;return;}
   leader=lastWinner;trick.clear();current=new KlaberTrick(leader,trump);
  }
 }
 int turn(){return ended?-1:!bids.finished()?bids.currentPlayer():current.next();}
 void automatic(){
  for(int guard=0;guard<200&&!ended&&bots[turn()];guard++){
   int p=turn();
   if(!bids.finished())action(p,"B",KlaberAI.bid(deal.hand(p),bids.highestBid()));
   else{
    if(!declared[p])action(p,"D",0);
    if(eligible[p]&&!bella[p])action(p,"E",0);
    action(p,"P",id(KlaberAI.choose(hands.get(p),trick,leader,p,trump)));
   }
  }
 }
 Map<String,Object> view(int p){
  Map<String,Object> m=new HashMap<>();
  m.put("turn",turn());m.put("ended",ended);m.put("redeal",redeal);
  m.put("bidding",!bids.finished());m.put("bid",bids.highestBid());m.put("bidder",bids.winner());
  m.put("trump",trump==null?-1:trump.ordinal());m.put("leader",leader);m.put("tricks",tricks);
  m.put("meldHistory",new ArrayList<>(meldHistory));m.put("meldResult",meldResult);
  m.put("history",new ArrayList<>(history));m.put("bidHistory",new ArrayList<>(bidHistory));
  m.put("callSeat",callSeat);m.put("callText",callText);m.put("callSeq",callSeq);m.put("callHistory",new ArrayList<>(callHistory));
  m.put("lastLeader",lastLeader);List<Integer> previous=new ArrayList<>();for(Card c:lastTrick)previous.add(id(c));m.put("lastTrick",previous);
  m.put("winner",lastWinner);m.put("level",kontra==null?0:kontra.level());
  m.put("canKontra",kontra!=null&&!ended&&kontra.canCall(p%2));
  m.put("canBella",trump!=null&&!ended&&eligible[p]&&!bella[p]);
  m.put("canMeld",trump!=null&&!ended&&turn()==p&&!declared[p]&&!KlaberMelds.detect(hands.get(p)).isEmpty());
  List<Integer> hand=new ArrayList<>(),legal=new ArrayList<>(),table=new ArrayList<>();
  if(!hands.isEmpty()){
   for(Card c:hands.get(p))hand.add(id(c));
   if(turn()==p&&!ended)for(Card c:KlaberRules.legalCards(hands.get(p),trick.isEmpty()?null:trick.get(0).suit,trump))legal.add(id(c));
  }else for(Card c:deal.hand(p))hand.add(id(c));
  for(Card c:trick)table.add(id(c));
  m.put("hand",hand);m.put("legal",legal);m.put("table",table);
  List<Integer> totals=new ArrayList<>();for(int i=0;i<2;i++)totals.add((score[i]+meldPoints[i]+bellaPoints[i])*(kontra==null?1:kontra.multiplier()));
  m.put("scores",totals);return m;
 }
}
