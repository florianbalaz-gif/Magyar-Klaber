package de.balaz.klaber;
import java.util.*;
public final class KlaberTrick {
 private final KlaberRules.Suit trump;
 private final int first;
 private final List<KlaberRules.Card> cards=new ArrayList<>();
 private static final int[] NORMAL={0,1,2,6,3,4,5,7};
 private static final int[] TRUMP={0,1,6,4,7,2,3,5};
 private static final int[] POINTS={0,0,0,10,2,3,4,11};
 public KlaberTrick(int first,KlaberRules.Suit trump){if(first<0||first>3)throw new IllegalArgumentException();this.first=first;this.trump=Objects.requireNonNull(trump);}
 public int next(){return (first+cards.size())%4;}
 public boolean complete(){return cards.size()==4;}
 public void play(int player,KlaberRules.Card card,List<KlaberRules.Card> hand){
  if(complete()||player!=next()||!KlaberRules.legalCards(hand,cards.isEmpty()?null:cards.get(0).suit,trump).contains(card))throw new IllegalArgumentException("Illegal play");
  hand.remove(card);cards.add(card);
 }
 private int strength(KlaberRules.Card c){return c.suit==trump?100+TRUMP[c.rank.ordinal()]:c.suit==cards.get(0).suit?20+NORMAL[c.rank.ordinal()]:0;}
 public int winner(){if(!complete())throw new IllegalStateException();int best=0;for(int i=1;i<4;i++)if(strength(cards.get(i))>strength(cards.get(best)))best=i;return(first+best)%4;}
 public int points(){if(!complete())throw new IllegalStateException();int p=0;for(KlaberRules.Card c:cards)p+=c.suit==trump&&c.rank==KlaberRules.Rank.UNDER?20:c.suit==trump&&c.rank==KlaberRules.Rank.NINE?14:POINTS[c.rank.ordinal()];return p;}
}
