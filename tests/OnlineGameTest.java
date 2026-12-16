package de.balaz.klaber;
import java.util.*;
import de.balaz.klaber.KlaberRules.*;
public class OnlineGameTest {
 public static void main(String[] args){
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
