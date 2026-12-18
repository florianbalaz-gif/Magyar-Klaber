export const INVITE_MS=300000, OFFLINE_MS=60000, HEARTBEAT_MS=20000;
export function inviteState(invite,profile,table,now=Date.now()){
 const age=now-invite.createdAt;
 if(!Number.isFinite(age)||age>=INVITE_MS)return 'expired';
 if(table&&(!table.exists||table.owner!==invite.from||table.status!=='waiting'||table.players.length>=4||table.players.includes(invite.to)))return 'closed';
 if(!profile||!table)return 'checking';
 if(!Number.isFinite(profile.lastSeen)||now-profile.lastSeen>=OFFLINE_MS)return 'offline';
 return 'active';
}
export function countdown(ms){
 const sec=Math.max(0,Math.ceil(ms/1000));return Math.floor(sec/60)+':'+String(sec%60).padStart(2,'0');
}
