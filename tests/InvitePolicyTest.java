package de.balaz.klaber;
public class InvitePolicyTest {
 static void check(InvitePolicy.State want,long created,long now,boolean checked,boolean open,long seen){
  if(InvitePolicy.state(created,now,checked,open,seen)!=want)throw new AssertionError(want);
 }
 public static void main(String[] args){
  long t=1000000;
  check(InvitePolicy.State.ACTIVE,t,t,true,true,t);
  check(InvitePolicy.State.ACTIVE,t,t+59999,true,true,t);
  check(InvitePolicy.State.OFFLINE,t,t+60000,true,true,t);
  check(InvitePolicy.State.CHECKING,t,t,false,true,t);
  check(InvitePolicy.State.CLOSED,t,t,true,false,t);
  check(InvitePolicy.State.ACTIVE,t,t+299999,true,true,t+299999);
  check(InvitePolicy.State.EXPIRED,t,t+300000,true,true,t+300000);
  if(!InvitePolicy.countdown(t,t).equals("5:00")||!InvitePolicy.countdown(t,t+300000).equals("0:00"))throw new AssertionError("Countdown");
  System.out.println("Android invitation policy passed.");
 }
}
