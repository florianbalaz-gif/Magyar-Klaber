package de.balaz.klaber;
import java.util.*;
public final class KlaberMelds {
 public static List<KlaberRules.Meld> detect(List<KlaberRules.Card> hand) {
  List<KlaberRules.Meld> result=new ArrayList<>();
  for(KlaberRules.Suit suit:KlaberRules.Suit.values()){
   boolean[] present=new boolean[8];
   for(KlaberRules.Card card:hand)if(card.suit==suit)present[card.rank.ordinal()]=true;
   int start=0;
   while(start<8){
    if(!present[start]){start++;continue;}
    int end=start;
    while(end<8&&present[end])end++;
    int length=end-start;
    if(length>=3)result.add(new KlaberRules.Meld(length,end-1,suit,length==3?20:length==4?50:100));
    start=end;
   }
  }
  return result;
 }
 public static boolean hasBella(List<KlaberRules.Card> hand,KlaberRules.Suit trump){
  boolean king=false,ober=false;
  for(KlaberRules.Card c:hand)if(c.suit==trump){
   king|=c.rank==KlaberRules.Rank.KING;
   ober|=c.rank==KlaberRules.Rank.OBER;
  }
  return king&&ober;
 }
 private KlaberMelds(){}
}
