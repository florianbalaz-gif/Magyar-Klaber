package de.balaz.klaber;
public final class KlaberBidding {
 private int current, highest, winner=-1, passes;
 private boolean finished;
 public KlaberBidding(int firstPlayer){if(firstPlayer<0||firstPlayer>3)throw new IllegalArgumentException();current=firstPlayer;}
 public int currentPlayer(){return current;}
 public int highestBid(){return highest;}
 public int winner(){return winner;}
 public boolean finished(){return finished;}
 public boolean redeal(){return finished&&highest==0;}
 public KlaberRules.Suit trump(){return highest==0?null:KlaberRules.Suit.values()[highest-1];}
 public void bid(int player,int value){
  if(finished||player!=current||value<0||value>4||(value!=0&&value<=highest))throw new IllegalArgumentException("Invalid bid");
  if(value==0){passes++;if(passes>=(highest==0?4:3))finished=true;}
  else{highest=value;winner=player;passes=0;if(value==4)finished=true;}
  if(!finished)current=(current+1)%4;
 }
}
