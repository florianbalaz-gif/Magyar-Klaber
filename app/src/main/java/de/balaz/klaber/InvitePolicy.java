package de.balaz.klaber;

/** Shared timing contract with hosting/invite-policy.mjs. */
final class InvitePolicy {
 static final long VALID_MS=300000, OFFLINE_MS=60000, HEARTBEAT_MS=20000;
 enum State { CHECKING, ACTIVE, EXPIRED, CLOSED, OFFLINE }
 static State state(long created,long now,boolean checked,boolean open,long seen){
  if(created<=0||now-created>=VALID_MS)return State.EXPIRED;
  if(!checked)return State.CHECKING;
  if(!open)return State.CLOSED;
  return seen<=0||now-seen>=OFFLINE_MS?State.OFFLINE:State.ACTIVE;
 }
 static String countdown(long created,long now){
  long seconds=Math.max(0,(created+VALID_MS-now+999)/1000);
  return String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
 }
}
