package de.balaz.klaber;
import java.util.*;
public final class KlaberRules {
 public enum Suit { EICHEL, BLATT, SCHELLEN, HERZ }
 public enum Rank { SEVEN, EIGHT, NINE, TEN, UNDER, OBER, KING, ACE }
 public static final class Card {
  public final Suit suit; public final Rank rank;
  public Card(Suit suit, Rank rank) { this.suit=suit; this.rank=rank; }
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
