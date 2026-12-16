package de.balaz.klaber;
public final class KlaberKontra {
 private final int declaringTeam;
 private int level;
 private static final String[] NAMES={"","KONTRA","REKONTRA","SUBKONTRA","HIRSCHKONTRA"};
 public KlaberKontra(int declaringTeam){if(declaringTeam<0||declaringTeam>1)throw new IllegalArgumentException();this.declaringTeam=declaringTeam;}
 public int level(){return level;}
 public int multiplier(){return 1<<level;}
 public String name(){return NAMES[level];}
 public boolean canCall(int team){return level<4&&team==(declaringTeam+1+level)%2;}
 public String call(int team){if(!canCall(team))throw new IllegalStateException("Invalid kontra");level++;return name();}
 public int apply(int points){return Math.multiplyExact(points,multiplier());}
}
