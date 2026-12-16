package de.balaz.klaber;
import java.util.*;
public final class KlaberDeal {
 private final List<KlaberRules.Card> deck=new ArrayList<>();
 private final List<List<KlaberRules.Card>> hands=new ArrayList<>();
 private int cursor=0;
 public KlaberDeal(Random random){
  for(KlaberRules.Suit s:KlaberRules.Suit.values())for(KlaberRules.Rank r:KlaberRules.Rank.values())deck.add(new KlaberRules.Card(s,r));
  Collections.shuffle(deck,random);
  for(int i=0;i<4;i++)hands.add(new ArrayList<>());
 }
 private void packet(int first,int count){
  for(int i=0;i<4;i++)for(int j=0;j<count;j++)hands.get((first+i)%4).add(deck.get(cursor++));
 }
 public void initial(int first){if(cursor!=0||first<0||first>3)throw new IllegalStateException();packet(first,3);packet(first,2);}
 public void finish(int first){if(cursor!=20||first<0||first>3)throw new IllegalStateException();packet(first,3);}
 public List<KlaberRules.Card> hand(int player){return new ArrayList<>(hands.get(player));}
 public static void sort(List<KlaberRules.Card> cards,KlaberRules.Suit trump){
  int[] normal={0,1,2,6,3,4,5,7};
  int[] special={0,1,6,5,7,3,4,2};
  // Trump order: Unter, nine, ace, ten, king, ober, eight, seven.
  int[] tr={0,1,6,4,7,2,3,5};
  cards.sort(Comparator.comparingInt((KlaberRules.Card c)->c.suit==trump?-1:c.suit.ordinal()).thenComparingInt(c->-(c.suit==trump?tr:normal)[c.rank.ordinal()]));
 }
}
