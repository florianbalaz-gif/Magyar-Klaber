package de.balaz.klaber;
import java.util.*;
public final class KlaberAI {
 private static int strength(KlaberRules.Card c,KlaberRules.Suit lead,KlaberRules.Suit trump){
 return KlaberRules.strength(c,lead,trump);
 }
 public static int bid(List<KlaberRules.Card> hand,int highest){
 int best=0,bestScore=0;
 for(KlaberRules.Suit s:KlaberRules.Suit.values()){
 int value=s.ordinal()+1,score=0;
 for(KlaberRules.Card c:hand)if(c.suit==s)score+=2+KlaberRules.trumpRank(c.rank);
 if(value>highest&&score>=15&&score>bestScore){best=value;bestScore=score;}
 }
 return best;
 }
 public static KlaberRules.Card choose(List<KlaberRules.Card> hand,List<KlaberRules.Card> played,int first,int player,KlaberRules.Suit trump){
 KlaberRules.Suit lead=played.isEmpty()?null:played.get(0).suit;
 List<KlaberRules.Card> legal=KlaberRules.legalCards(hand,lead,trump);
 if(legal.isEmpty())throw new IllegalStateException("Empty hand");
 Comparator<KlaberRules.Card> cost=Comparator.comparingInt(c->(c.suit==trump?20+KlaberRules.trumpRank(c.rank):KlaberRules.normalRank(c.rank)));
 if(played.isEmpty())return Collections.max(legal,cost);
 int best=0;
 for(int i=1;i<played.size();i++)if(strength(played.get(i),lead,trump)>strength(played.get(best),lead,trump))best=i;
 if(((first+best)%4)%2==player%2)return Collections.min(legal,cost);
 List<KlaberRules.Card> winning=new ArrayList<>();
 for(KlaberRules.Card c:legal)if(strength(c,lead,trump)>strength(played.get(best),lead,trump))winning.add(c);
 return Collections.min(winning.isEmpty()?legal:winning,cost);
 }
 private KlaberAI(){}
}
