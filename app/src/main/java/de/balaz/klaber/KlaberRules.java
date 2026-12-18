package de.balaz.klaber;
import java.util.*;
public final class KlaberRules {
 public enum Suit { EICHEL, BLATT, SCHELLEN, HERZ }
 public enum Rank { SEVEN, EIGHT, NINE, TEN, UNDER, OBER, KING, ACE }
 public static final class Card {
  public final Suit suit; public final Rank rank;
  public Card(Suit suit, Rank rank) { this.suit=suit; this.rank=rank; }
  @Override public boolean equals(Object other) {
   if(this==other)return true;
   if(!(other instanceof Card))return false;
   Card card=(Card)other;
   return suit==card.suit && rank==card.rank;
  }
  @Override public int hashCode(){return 31*suit.ordinal()+rank.ordinal();}
 }
 // The Ober of the trump suit is the highest trump and is worth 20 points.
 // Normal suit: 7 < 8 < 9 < Unter < Ober < König < 10 < Ass.
 private static final int[] NORMAL_RANK={0,1,2,6,3,4,5,7};
 private static final int[] TRUMP_RANK={0,1,6,4,2,7,3,5};
 private static final int[] CARD_POINTS={0,0,0,10,2,3,4,11};
 public static int trumpRank(Rank rank){return TRUMP_RANK[rank.ordinal()];}
 public static int normalRank(Rank rank){return NORMAL_RANK[rank.ordinal()];}
 public static int strength(Card c,Suit lead,Suit trump){
  return c.suit==trump?100+trumpRank(c.rank):c.suit==lead?20+normalRank(c.rank):0;
 }
 public static int cardPoints(Card c,Suit trump){
  if(c.suit==trump&&c.rank==Rank.OBER)return 20;
  if(c.suit==trump&&c.rank==Rank.NINE)return 14;
  return CARD_POINTS[c.rank.ordinal()];
 }
 public static List<Card> legalCards(List<Card> hand, Suit lead, Suit trump) {
  if (lead==null) return new ArrayList<>(hand);
  List<Card> result=new ArrayList<>();
  for(Card c:hand) if(c.suit==lead) result.add(c);
  if(!result.isEmpty()) return result;
  for(Card c:hand) if(c.suit==trump) result.add(c);
  return result.isEmpty()?new ArrayList<>(hand):result;
 }
 public static final class Meld {
  public final int length, high, points; public final Suit suit;
  public Meld(int length,int high,Suit suit,int points) {
   this.length=length; this.high=high; this.suit=suit; this.points=points;
  }
 }
 public static int compare(Meld a,Meld b,Comparator<Suit> tieBreak) {
  int c=Integer.compare(a.length,b.length);
  if(c==0)c=Integer.compare(a.high,b.high);
  return c==0?tieBreak.compare(a.suit,b.suit):c;
 }
 public static Comparator<Suit> meldTieBreak(Suit trump){return Comparator.comparingInt(x->x==trump?1:0);}
 public static Map<String,Object> meldResult(List<Meld> a,List<Meld> b,Suit trump){
  Comparator<Suit> tie=meldTieBreak(trump);
  Comparator<Meld> order=(x,y)->compare(x,y,tie);
  Meld x=a.isEmpty()?null:Collections.max(a,order),y=b.isEmpty()?null:Collections.max(b,order);
  int c=x==null?(y==null?0:-1):y==null?1:compare(x,y,tie);
  String reason=x==null&&y==null?"none":x==null||y==null?"only":x.length!=y.length?"length":x.high!=y.high?"height":c!=0?"trump":"tie";
  int[] points=meldScores(a,b,tie);
  Map<String,Object> m=new HashMap<>();
  m.put("winner",c>0?0:c<0?1:-1);m.put("reason",reason);m.put("points",Arrays.asList(points[0],points[1]));
  return m;
 }
 public static int[] meldScores(List<Meld> a,List<Meld> b,Comparator<Suit> tieBreak) {
  Comparator<Meld> order=(x,y)->compare(x,y,tieBreak);
  int c=a.isEmpty()?(b.isEmpty()?0:-1):b.isEmpty()?1:order.compare(Collections.max(a,order),Collections.max(b,order));
  int[] scores=new int[2];
  if(c>0)for(Meld m:a)scores[0]+=m.points;
  if(c<0)for(Meld m:b)scores[1]+=m.points;
  return scores;
 }
 private KlaberRules(){}
}
