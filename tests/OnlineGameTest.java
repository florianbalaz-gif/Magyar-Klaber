package de.balaz.klaber;
import java.util.*;
import de.balaz.klaber.KlaberRules.*;
public class OnlineGameTest {
 static Card card(Suit s,Rank r){return new Card(s,r);}
 static void testNormalRank(){
  Rank[] order={Rank.SEVEN,Rank.EIGHT,Rank.NINE,Rank.UNDER,Rank.OBER,Rank.KING,Rank.TEN,Rank.ACE};
  for(Suit suit:Suit.values())for(Suit trump:Suit.values())if(suit!=trump){
   for(int i=1;i<order.length;i++){
    Card lower=card(suit,order[i-1]),higher=card(suit,order[i]);
    if(KlaberRules.strength(higher,suit,trump)<=KlaberRules.strength(lower,suit,trump))
     throw new AssertionError("Normal rank order");
   }
  }
 }
 static void testNormalTenWins(){
  for(Suit suit:Suit.values())for(Suit trump:Suit.values())if(suit!=trump){
   Rank[] ranks={Rank.KING,Rank.TEN,Rank.OBER,Rank.UNDER};
   for(int first=0;first<4;first++){
    KlaberTrick trick=new KlaberTrick(first,trump);
    for(int i=0;i<4;i++){
     int seat=(first+i)%4;Card c=card(suit,ranks[seat]);
     trick.play(seat,c,new ArrayList<>(Collections.singletonList(c)));
    }
    if(trick.winner()!=1)throw new AssertionError("Normal ten must beat king");
   }
   if(KlaberRules.strength(card(suit,Rank.ACE),suit,trump)<=KlaberRules.strength(card(suit,Rank.TEN),suit,trump))
    throw new AssertionError("Normal ace must beat ten");
  }
 }
 static void testCardPoints(){
  int[] normal={0,0,0,10,2,3,4,11};
  for(Suit suit:Suit.values())for(Suit trump:Suit.values())for(Rank rank:Rank.values()){
   int expected=suit==trump&&rank==Rank.OBER?20:suit==trump&&rank==Rank.NINE?14:normal[rank.ordinal()];
   if(KlaberRules.cardPoints(card(suit,rank),trump)!=expected)
    throw new AssertionError("Card points: "+suit+" "+rank+" trump "+trump);
  }
 }
 static void testTrumpOber(){
  for(Suit trump:Suit.values()){
   Card ober=card(trump,Rank.OBER),ace=card(trump,Rank.ACE);
   if(KlaberRules.cardPoints(ober,trump)!=20)throw new AssertionError("Ober points");
   for(Rank rank:Rank.values())if(rank!=Rank.OBER&&KlaberRules.strength(ober,trump,trump)<=KlaberRules.strength(card(trump,rank),trump,trump))throw new AssertionError("Ober rank");
   for(int oberSeat=0;oberSeat<4;oberSeat++)for(int aceSeat=0;aceSeat<4;aceSeat++)if(oberSeat!=aceSeat){
    KlaberTrick trick=new KlaberTrick(0,trump);
    for(int p=0;p<4;p++){
     Card c=p==oberSeat?ober:p==aceSeat?ace:card(Suit.values()[(trump.ordinal()+p+1)%4]==trump?Suit.values()[(trump.ordinal()+1)%4]:Suit.values()[(trump.ordinal()+p+1)%4],Rank.SEVEN);
     List<Card> hand=new ArrayList<>();hand.add(c);trick.play(p,c,hand);
    }
    if(trick.winner()!=oberSeat)throw new AssertionError("Ace beat trump Ober");
   }
  }
 }
 static void testMeldDecisions(){
  Suit t=Suit.HERZ;
  Meld e=new Meld(3,5,Suit.EICHEL,20),b=new Meld(3,5,Suit.BLATT,20),h=new Meld(3,5,t,20),q=new Meld(4,4,Suit.SCHELLEN,50),higher=new Meld(3,6,Suit.BLATT,20);
  if(!Arrays.equals(KlaberRules.meldScores(List.of(e),List.of(b),KlaberRules.meldTieBreak(t)),new int[]{0,0}))throw new AssertionError("Equal nontrump height must tie");
  if(!Arrays.equals(KlaberRules.meldScores(List.of(e),List.of(h),KlaberRules.meldTieBreak(t)),new int[]{0,20}))throw new AssertionError("Trump must win equal height");
  if(!Arrays.equals(KlaberRules.meldScores(List.of(q,e),List.of(h),KlaberRules.meldTieBreak(t)),new int[]{70,0}))throw new AssertionError("All winning-team meld points count");
  if(!Arrays.equals(KlaberRules.meldScores(List.of(h),List.of(higher),KlaberRules.meldTieBreak(t)),new int[]{0,20}))throw new AssertionError("Higher sequence wins before trump");
  if(!"tie".equals(KlaberRules.meldResult(List.of(e),List.of(b),t).get("reason")))throw new AssertionError("Tie explanation");
  if(!"trump".equals(KlaberRules.meldResult(List.of(h),List.of(b),t).get("reason")))throw new AssertionError("Trump explanation");
 }
 static void testCalls(){
  OnlineGame g=new OnlineGame(123,new boolean[]{false,false,false,false});
  g.action(0,"B",1);g.action(1,"B",0);g.action(2,"B",2);g.action(3,"B",0);g.action(0,"B",0);g.action(1,"B",0);
  List<?> history=(List<?>)g.view(0).get("callHistory");
  List<String> expected=Arrays.asList("1 · Eichel","Passe","2 · Blatt","Passe","Passe","Passe");
  if(history.size()!=expected.size())throw new AssertionError("Missing calls");
  for(int i=0;i<history.size();i++){Map<?,?> e=(Map<?,?>)history.get(i);if(!expected.get(i).equals(e.get("text"))||!Integer.valueOf(i+1).equals(e.get("seq")))throw new AssertionError("Incorrect call history");}
 }
 public static void main(String[] args){testCalls();
  // Online hand and legal cards are decoded separately from the server view.
  KlaberRules.Card handCard=new KlaberRules.Card(KlaberRules.Suit.BLATT,KlaberRules.Rank.OBER);
  KlaberRules.Card legalCard=new KlaberRules.Card(KlaberRules.Suit.BLATT,KlaberRules.Rank.OBER);
  if(!java.util.Collections.singletonList(legalCard).contains(handCard))
   throw new AssertionError("Decoded legal card must match the hand");
  if(handCard.equals(new KlaberRules.Card(KlaberRules.Suit.HERZ,KlaberRules.Rank.OBER)))
   throw new AssertionError("Different suits must remain distinct");

  testMeldDecisions();
  testCardPoints();
  testNormalRank();
  testNormalTenWins();
  testTrumpOber();
  int played=0,redeals=0;
  for(int seed=0;seed<1000;seed++){
   OnlineGame g=new OnlineGame(seed,new boolean[4]);
   Random r=new Random(seed*17L);
   for(int step=0;step<200&&!g.ended;step++){
    int p=g.turn();
    if(!g.bids.finished()){
     int bid=KlaberAI.bid(g.deal.hand(p),g.bids.highestBid());
     g.action(p,"B",bid);
    }else{
     if(!g.declared[p])g.action(p,"D",0);
     if(g.eligible[p]&&!g.bella[p])g.action(p,"E",0);
     List<Card> legal=KlaberRules.legalCards(g.hands.get(p),g.trick.isEmpty()?null:g.trick.get(0).suit,g.trump);
     g.action(p,"P",OnlineGame.id(legal.get(r.nextInt(legal.size()))));
    }
   }
   if(!g.ended)throw new AssertionError("Game stalled: "+seed);
   if(g.redeal)redeals++;else{
    if(g.tricks!=8)throw new AssertionError("Trick count");
    for(List<Card> h:g.hands)if(!h.isEmpty())throw new AssertionError("Cards remaining");
    played++;
   }
  }
  System.out.println("Completed games: "+played+", redeals: "+redeals);
 }
}
