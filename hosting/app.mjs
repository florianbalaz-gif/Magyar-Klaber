import {replay,suits,ranks,leadingSeat} from './engine.mjs';
import {INVITE_MS,OFFLINE_MS,HEARTBEAT_MS,inviteState,countdown} from './invite-policy.mjs';
const root=document.querySelector('#app');
let guestName='',guestCharacter=0,user=null,db,auth,F,Auth,ready=false,roomId=null,room=null,view=null,offline=null,stops=[],busy=false,profile=null,muted=true;
const music=new Audio('assets/violin_csardas.mp3'),snapSound=new Audio('assets/trick_snap.wav');music.loop=true;music.volume=.35;snapSound.volume=.65;let lastCall=-1,lastTricks=-1,lastScores=null,shownTrick=null,trickTimer=null;
let playFrame=null,frameTimer=null,playedCount=null,animating=false,frameTarget=0;
const reactionIcons=['😂','👍','😮','😎','👏','❤️','🍻','🖕','💩'];
let reactions=new Map(),reactionTimer=null,lastReactionAt=0;
const characterLabels=['Miklós','Ilona','István','Éva'];
const validCharacter=n=>Number.isInteger(n)&&n>=0&&n<4;
function storedCharacter(p,fallback=0){if(validCharacter(p?.character))return p.character;return /^avatar:[0-3]$/.test(p?.photo)?Number(p.photo.slice(-1)):fallback;}
function ownCharacter(){return user?.isAnonymous?guestCharacter:user?storedCharacter(profile):storedCharacter({character:Number(localStorage.getItem('klaber-character')??0)});}
function characterPicker(selected,onChange){let box=el('section',null,'character-picker');box.append(el('strong','Tischcharakter auswählen'));let row=el('div',null,'character-choices');characterLabels.forEach((name,i)=>{let b=button('',async()=>{await onChange(i);for(let n=0;n<row.children.length;n++)row.children[n].setAttribute('aria-pressed',String(n===i));});b.setAttribute('aria-pressed',String(i===selected));let img=el('img');img.src='assets/player_'+i+'.webp';img.alt='';b.append(img,el('span',name));row.append(b);});box.append(row);return box;}
const symbols=['♣','♠','◉','♥'],inks=['#754327','#216348','#956019','#a52c3b'];
const el=(tag,txt,cls)=>{let e=document.createElement(tag);if(txt!=null)e.textContent=txt;if(cls)e.className=cls;return e;};
function button(txt,fn,disabled=false){let b=el('button',txt);b.disabled=disabled;b.onclick=()=>{try{Promise.resolve(fn()).catch(showError);}catch(e){showError(e);}};return b;}
function actions(...items){let a=el('div',null,'actions');a.append(...items);return a;}
function showError(e){
 let messages={'auth/unauthorized-domain':'Google-Anmeldung für diese Web-Adresse noch nicht freigegeben. Du kannst die APK herunterladen oder gegen KI spielen.',
 'auth/popup-blocked':'Das Anmeldefenster wurde vom Browser blockiert. Erlaube Pop-ups für diese Seite und versuche es erneut.',
 'auth/popup-closed-by-user':'Das Anmeldefenster wurde geschlossen.',
 'auth/cancelled-popup-request':'Der Anmeldeversuch wurde abgebrochen. Tippe einmal auf „Mit Google anmelden“.',
 'auth/operation-not-allowed':'Gastzugang ist in Firebase noch nicht aktiviert.',
 'auth/network-request-failed':'Die Google-Anmeldung ist wegen einer Netzwerkstörung fehlgeschlagen.'};
 if(e?.code==='permission-denied')e=Error('Firebase-Berechtigung verweigert ('+e.code+').');
 let s=document.querySelector('.status');if(!s){s=el('p',null,'status error');root.prepend(s);}s.classList.add('error');s.textContent=messages[e?.code]||e?.message||String(e);}
function clean(){KlaberPremium.unmount();document.body.classList.remove("kp-mode");clearTimeout(frameTimer);frameTimer=null;playFrame=null;playedCount=null;animating=false;frameTarget=0;clearTimeout(reactionTimer);reactions.clear();lastScores=null;for(let stop of guestStops.values())stop();guestStops.clear();names.clear();photos.clear();characters.clear();clearTimeout(trickTimer);trickTimer=null;shownTrick=null;for(let stop of stops)stop();stops=[];roomId=null;room=null;view=null;offline=null;busy=false;}
function home(){
 clean();document.body.classList.remove('game-mode');root.replaceChildren();
 let hero=el('section',null,'cafe-hero');
 let heading=el('div',null,'hero-heading');heading.append(el('span','MAGYAR KARTENCAFÉ','eyebrow'),el('h2','Der Spieltisch'),el('p','Ungarisches Blatt · Vier Plätze · Zwei Teams'));
 hero.append(heading,tableVisual(['local','bot:1','bot:2','bot:3'],null,0));root.append(hero);
 let panel=el('section',null,'panel home-panel');panel.append(el('h2','Spielen'),el('p','Web und Android spielen am selben Tisch.'));
 panel.append(actions(button('Gegen 3 KI spielen',()=>startOffline()),ready&&user?button('Privaten Tisch erstellen',()=>create(false)):button('Mit Google anmelden',login)));
 if(ready&&!user)panel.append(actions(button('Als Gast spielen',startGuest)));
 let apk=el('a','Android-APK herunterladen','button');apk.href='https://github.com/florianbalaz-gif/Magyar-Klaber/releases/latest/download/Magyar-Klaber.apk';
 panel.append(actions(apk));
 if(sessionStorage.getItem('klaber-login-fallback')&&ready&&!user){
  panel.append(actions(button('Google-Anmeldung im Fenster',()=>login(true))));
 }
 if(ready&&user?.isAnonymous){
  panel.append(el('p',guestName+' · GAST'));
  let name=el('input');name.placeholder='Gastname';name.value=guestName;
  panel.append(actions(name,button('Gastname ändern',()=>saveGuestName(name.value))));
  panel.append(characterPicker(guestCharacter,saveGuestCharacter));
  panel.append(actions(button('Zufälligen Tisch finden',randomTable)));
  let code=el('input');code.placeholder='Einladungscode';code.value=new URLSearchParams(location.search).get('table')||'';
  panel.append(actions(code,button('Tisch beitreten',()=>join(code.value.trim()))));
  panel.append(actions(button('Gastsitzung beenden',endGuest)));
 }else if(ready&&user){
  let name=el('input');name.placeholder='Spielername';name.value=profile?.name||user.displayName||'Spieler';
  let chosen=ownCharacter();panel.append(characterPicker(chosen,i=>{chosen=i;}));
  panel.append(actions(name,button('Profil speichern',()=>saveProfile(name.value,chosen))));
  panel.append(actions(button('Zufälligen Tisch finden',randomTable)));
  let code=el('input');code.placeholder='Einladungscode';code.value=new URLSearchParams(location.search).get('table')||'';
  panel.append(actions(code,button('Tisch beitreten',()=>join(code.value.trim()))));
  let saved=localStorage.getItem('table:'+user.uid);if(saved)panel.append(actions(button('Gespeicherten Tisch öffnen',()=>watch(saved))));
  panel.append(actions(button('Abmelden',()=>Auth.signOut(auth))));
 }else if(!ready)panel.append(el('p','Online-Verbindung wird vorbereitet oder ist derzeit nicht verfügbar. KI-Spiel ist lokal möglich.','status'));
 if(!user)panel.append(characterPicker(ownCharacter(),i=>localStorage.setItem('klaber-character',i)));
 panel.append(actions(button('Spielregeln',()=>{location.href='/rules.html';}),
  button('Die Geschichte des Kláber',()=>{location.href='/geschichte.html';})));
 root.append(panel);
}
// Presence uses the same server-timestamp field as the Android app.
const presenceAge=OFFLINE_MS;
let presenceInterval=null,inviteStop=null,inviteClock=null,receivedInvites=[],onlineButton=null,inboxButton=null;
let inviteTracks=new Map(),inviteBody=null,announcedInvites=new Set();
function stopInvites(){
 if(inviteStop)inviteStop();inviteStop=null;clearInterval(inviteClock);inviteClock=null;
 for(const t of inviteTracks.values())t.stops.forEach(stop=>stop());
 inviteTracks.clear();receivedInvites=[];announcedInvites.clear();
 if(inviteBody?.isConnected)inviteBody.closest('dialog')?.close();inviteBody=null;
}
const invitationRef=id=>ref('klaberInvites',id);
function sameInvitation(s,t){return s.exists()&&s.data().createdAt?.toMillis()===t.createdAt&&s.data().table===t.table&&s.data().from===t.from&&s.data().to===t.to;}
async function removeInvite(t){
 if(t.removing||Date.now()<(t.retryAt||0))return;t.removing=true;
 try{await F.runTransaction(db,async tx=>{let r=invitationRef(t.id),s=await tx.get(r);if(sameInvitation(s,t))tx.delete(r);});}
 catch(e){t.removing=false;t.retryAt=Date.now()+15000;throw e;}
}
function invitationTone(){
 if(muted||Number(localStorage.getItem('klaber-sfx')??.8)===0)return;
 try{let ac=new AudioContext(),osc=ac.createOscillator(),gain=ac.createGain();osc.connect(gain);gain.connect(ac.destination);
 let now=ac.currentTime;osc.frequency.setValueAtTime(660,now);osc.frequency.setValueAtTime(880,now+.12);
 gain.gain.setValueAtTime(.13,now);gain.gain.exponentialRampToValueAtTime(.001,now+.3);osc.start(now);osc.stop(now+.31);osc.onended=()=>ac.close();}catch{}
}
function refreshInvites(){
 const now=Date.now(),active=[];
 for(const t of inviteTracks.values()){
  const status=inviteState(t,t.profile,t.room,now);
  if(status==='active'&&!t.removing){
   active.push(t);let key=t.id+':'+t.createdAt;
   if(!announcedInvites.has(key)){announcedInvites.add(key);invitationTone();showPresenceMessage((t.profile.name||'Ein Spieler')+' lädt dich ein.');}
  }else if(['closed','expired','offline'].includes(status))removeInvite(t).catch(()=>{});
 }
 receivedInvites=active.sort((a,b)=>b.createdAt-a.createdAt);
 if(inboxButton)inboxButton.textContent='Einladungen'+(active.length?' · '+active.length:'');
 if(inviteBody?.isConnected)drawInvites();
}
function syncInvites(snap){
 if(snap.metadata.fromCache)return;
 let newest=new Map();
 for(const d of snap.docs){
  const v=d.data(),createdAt=v.createdAt?.toMillis();
  if(!Number.isFinite(createdAt)||d.metadata.hasPendingWrites)continue;
  const t={...v,id:d.id,createdAt};
  const old=newest.get(t.from);
  if(!old||t.createdAt>old.createdAt){if(old)removeInvite(old).catch(()=>{});newest.set(t.from,t);}
  else removeInvite(t).catch(()=>{});
 }
 const wanted=new Map([...newest.values()].map(t=>[t.id,t]));
 for(const [id,t] of inviteTracks)if(!wanted.has(id)||wanted.get(id).createdAt!==t.createdAt){
  t.stops.forEach(stop=>stop());inviteTracks.delete(id);
 }
 for(const [id,t] of wanted)if(!inviteTracks.has(id)){
  t.stops=[];inviteTracks.set(id,t);
  if(Date.now()-t.createdAt>=INVITE_MS)continue;
  t.stops.push(F.onSnapshot(ref('klaberProfiles',t.from),{includeMetadataChanges:true},s=>{
   if(s.metadata.fromCache)return;t.profile=s.exists()?{name:s.data().name,lastSeen:s.data().lastSeen?.toMillis()}:{lastSeen:0};refreshInvites();
  },()=>{}));
  t.stops.push(F.onSnapshot(table(t.table),{includeMetadataChanges:true},s=>{
   if(s.metadata.fromCache)return;t.room=s.exists()?{...s.data(),exists:true}:{exists:false};refreshInvites();
  },()=>{}));
 }
 refreshInvites();
}

function showPresenceMessage(message){
 let toast=el('div',message,'presence-toast');document.body.append(toast);
 setTimeout(()=>toast.remove(),2600);
}
function onlineQuery(){
 return F.query(F.collection(db,'klaberProfiles'),F.where('lastSeen','>=',F.Timestamp.fromMillis(Date.now()-presenceAge)));
}
function validateGuestName(value){
 let n=value.trim();if(n.length<2||n.length>24)throw Error('Gastname muss 2 bis 24 Zeichen haben.');return n;
}
async function startGuest(){
 let value=prompt('Dein Gastname (2–24 Zeichen)','Gastspieler');if(value===null)return;
 guestName=validateGuestName(value);guestCharacter=0;
 await Auth.setPersistence(auth,Auth.inMemoryPersistence);
 await Auth.signInAnonymously(auth);
}
const guestRef=id=>ref('klaberTables',id,'guests',user.uid);
async function publishGuest(id){
 if(user?.isAnonymous)await F.setDoc(guestRef(id),{name:guestName,character:guestCharacter});
}
async function saveGuestName(value){
 let n=validateGuestName(value);
 if(roomId)await F.setDoc(guestRef(roomId),{name:n,character:guestCharacter});
 guestName=n;profile={name:n,guest:true,character:guestCharacter};if(roomId)render();else home();
}
async function saveGuestCharacter(i){if(!validCharacter(i))return;guestCharacter=i;if(profile)profile.character=i;if(roomId){await publishGuest(roomId);render();}}
async function endGuest(){
 if(auth.currentUser?.isAnonymous){try{await auth.currentUser.delete();}catch{await Auth.signOut(auth);}}
 guestName='';guestCharacter=0;
}
function setupPresence(){
 clearInterval(presenceInterval);presenceInterval=null;
 stopInvites();
 if(!onlineButton){
  onlineButton=button('Online · …',showOnline);onlineButton.classList.add('online-count');
  inboxButton=button('Einladungen',showInvites);inboxButton.classList.add('online-inbox');
  document.querySelector('#sound').before(onlineButton,inboxButton);
 }
 onlineButton.disabled=!user||!profile;inboxButton.hidden=!user||!profile;
 if(user?.isAnonymous){onlineButton.textContent='GAST';onlineButton.disabled=true;inboxButton.hidden=true;return;}
 if(!user||!profile){onlineButton.textContent='Online · –';return;}
 const tick=async()=>{
  if(document.visibilityState!=='visible'||!user)return;
  try{
   await F.updateDoc(ref('klaberProfiles',user.uid),{lastSeen:F.serverTimestamp()});
   let n=await F.getCountFromServer(onlineQuery());
   if(onlineButton)onlineButton.textContent='● '+n.data().count+' online';
  }catch{if(onlineButton)onlineButton.textContent='Online · –';}
 };
 tick();presenceInterval=setInterval(tick,HEARTBEAT_MS);
 inviteStop=F.onSnapshot(F.query(F.collection(db,'klaberInvites'),F.where('to','==',user.uid)),{includeMetadataChanges:true},syncInvites,()=>{});
 inviteClock=setInterval(refreshInvites,1000);
}
function openPresenceDialog(title){
 let old=document.querySelector('.presence-dialog');if(old)old.close();
 let dialog=el('dialog',null,'presence-dialog');dialog.append(el('h2',title));
 let body=el('div',null,'presence-list');dialog.append(body,button('Schließen',()=>dialog.close()));
 dialog.addEventListener('close',()=>dialog.remove(),{once:true});document.body.append(dialog);dialog.showModal();
 return body;
}
async function showOnline(){
 if(!user||!profile)return;
 let body=openPresenceDialog('Spieler online');body.append(el('p','Spieler werden geladen …'));
 let snap=await F.getDocs(onlineQuery());body.replaceChildren();
 let people=snap.docs.filter(d=>d.id!==user.uid&&!room?.players?.includes(d.id));
 if(!people.length)body.append(el('p','Zurzeit sind keine weiteren Spieler online.'));
 for(let d of people){
  let row=el('div',null,'presence-row');row.append(el('strong','● '+d.data().name));
  let canInvite=!roomId||(room?.status==='waiting'&&room.owner===user.uid);
  if(canInvite)row.append(button('An den Tisch einladen',async()=>{
   if(roomId)await sendInvite(roomId,d.id);else await create(false,d.id);
   document.querySelector('.presence-dialog')?.close();
  }));
  body.append(row);
 }
}
function showInvites(){
 inviteBody=openPresenceDialog('Deine Einladungen');drawInvites();
}
function drawInvites(){
 const body=inviteBody;if(!body?.isConnected)return;
 if(!receivedInvites.length){body.replaceChildren(el('p','Keine aktuellen Einladungen.'));return;}
 // Preserve controls/focus while the countdown ticks.
 const key=receivedInvites.map(t=>t.id+':'+t.createdAt).join('|');
 if(body.dataset.invites!==key||!body.querySelector('.invite-time')){
  body.dataset.invites=key;body.replaceChildren();
  for(const t of receivedInvites){
   let row=el('div',null,'presence-row');row.append(el('strong',(t.profile.name||'Spieler')+' lädt dich ein'),el('span','● Online','invite-status'));
   let clock=el('span','','invite-time');clock.dataset.id=t.id;row.append(clock);
   row.append(actions(button('Beitreten',async()=>{await join(t.table,t);body.closest('dialog')?.close();}),button('Ablehnen',async()=>{await removeInvite(t);refreshInvites();})));body.append(row);
  }
 }
 for(const t of receivedInvites){const clock=[...body.querySelectorAll('.invite-time')].find(e=>e.dataset.id===t.id);if(clock)clock.textContent='Noch '+countdown(t.createdAt+INVITE_MS-Date.now());}
}
document.addEventListener('visibilitychange',()=>{
 if(document.visibilityState==='visible'&&user&&!user.isAnonymous&&profile)F.updateDoc(ref('klaberProfiles',user.uid),{lastSeen:F.serverTimestamp()}).catch(()=>{});
});
let loginPending=false;
async function login(usePopup=false){
 if(loginPending)return;
 if(location.hostname==='balaz-klaber.web.app'){
  const target=new URL(location.href);target.hostname='balaz-klaber.firebaseapp.com';
  location.assign(target.href);return;
 }
 if(!ready)throw Error('Firebase ist derzeit nicht erreichbar.');
 loginPending=true;
 try{
  const provider=new Auth.GoogleAuthProvider();
  if(!usePopup&&/Android|iPhone|iPad|iPod/i.test(navigator.userAgent)){
   sessionStorage.setItem('klaber-login','pending');
   await Auth.signInWithRedirect(auth,provider);
  }else await Auth.signInWithPopup(auth,provider);
 }finally{loginPending=false;}
}
const ref=(...p)=>F.doc(db,...p);
const table=id=>ref('klaberTables',id),state=id=>ref('klaberTables',id,'private','state');
async function saveProfile(value,character=ownCharacter()){
 let name=value.trim();if(name.length<2||name.length>24)throw Error('Name muss 2 bis 24 Zeichen haben.');
 let data={name,nameLower:name.toLowerCase(),photo:profile?.photo||'avatar:0',character:validCharacter(character)?character:0,lastSeen:F.serverTimestamp()};
 await F.setDoc(ref('klaberProfiles',user.uid),data);profile=data;setupPresence();home();
}
async function create(pub,invite=null){
 if(!profile){home();throw Error('Bitte zuerst dein Profil speichern.');}
 let r=F.doc(F.collection(db,'klaberTables'));
 await F.setDoc(r,{owner:user.uid,players:[user.uid],public:pub,status:'waiting',createdAt:F.serverTimestamp(),seatOrder:[user.uid,'','','']});
 await publishGuest(r.id);watch(r.id);
 if(invite)await sendInvite(r.id,invite);
}
async function sendInvite(id,to){
 try{
 await F.setDoc(invitationRef(user.uid+'_'+to),{from:user.uid,to,table:id,createdAt:F.serverTimestamp()});
 }catch(e){throw Error('Einladung senden · '+(e.code||e.message));}
 showPresenceMessage('Einladung gesendet.');
}
async function randomTable(){
 let q=F.query(F.collection(db,'klaberTables'),F.where('public','==',true),F.limit(30));
 let snap=await F.getDocs(q),options=[];
 for(let d of snap.docs){let t=d.data();if(t.players.includes(user.uid)){watch(d.id);return;}if(t.status==='waiting'&&t.players.length<4)options.push(d.id);}
 if(options.length)await join(options[Math.floor(Math.random()*options.length)]);else await create(true);
}
function order(t){let a=[...(t.seatOrder||t.players)];while(a.length<4)a.push('');return a;}
async function join(id,invitation=null){
 if(!/^[A-Za-z0-9]{20}$/.test(id))throw Error('Ungültiger Einladungscode.');
 if(!profile)throw Error('Bitte zuerst dein Profil speichern.');
 if(roomId&&roomId!==id)throw Error('Bitte verlasse zuerst deinen aktuellen Tisch.');
 try{await F.runTransaction(db,async tx=>{
  let r=table(id),s=await tx.get(r);if(!s.exists())throw Error('Tisch nicht gefunden.');
  let t=s.data();
  if(invitation){
   const inv=await tx.get(invitationRef(invitation.id)),sender=await tx.get(ref('klaberProfiles',invitation.from));
   const p=sender.exists()?{lastSeen:sender.data().lastSeen?.toMillis()}:null;
   if(!sameInvitation(inv,invitation)||inviteState(invitation,p,{...t,exists:true})!=='active')throw Error('Einladung nicht mehr gültig.');
   tx.delete(invitationRef(invitation.id));
  }
  if(t.players.includes(user.uid))return;
  if(t.status!=='waiting'||t.players.length>=4)throw Error('Tisch voll oder gestartet.');
  let players=[...t.players,user.uid];
  if(t.seatOrder){let a=order(t),i=a.indexOf('');if(i<0)throw Error('Kein freier Platz');a[i]=user.uid;tx.update(r,{players,seatOrder:a});}
  else tx.update(r,{players});
 });}catch(e){throw Error('Tisch beitreten · '+(e.code||e.message));}await publishGuest(id);watch(id);
}
async function moveSeat(i){
 let id=roomId;await F.runTransaction(db,async tx=>{
  let r=table(id),s=await tx.get(r),t=s.data(),a=order(t);
  if(t.status!=='waiting'||!t.seatOrder||a[i]!==''||!a.includes(user.uid))throw Error('Platzwechsel nicht möglich.');
  a[a.indexOf(user.uid)]='';a[i]=user.uid;tx.update(r,{seatOrder:a});
 });
}
function scheduleReactionExpiry(){
 clearTimeout(reactionTimer);if(!reactions.size)return;
 let next=Math.min(...[...reactions.values()].map(r=>r.until));
 reactionTimer=setTimeout(()=>{
  for(let [key,r] of reactions)if(r.until<=Date.now())reactions.delete(key);
  if(roomId||offline)render();scheduleReactionExpiry();
 },Math.max(30,next-Date.now()+10));
}
function showReaction(p,value,at=Date.now()){
 if(!Number.isInteger(value)||value<0||value>=reactionIcons.length||at+3500<=Date.now())return;
 reactions.set(p,{value,until:at+3500});scheduleReactionExpiry();
}
async function sendReaction(value){
 if(Date.now()-lastReactionAt<2200)return;
 lastReactionAt=Date.now();
 if(offline){showReaction('local',value);render();return;}
 if(!roomId||!user)return;
 await F.setDoc(ref('klaberTables',roomId,'reactions',user.uid),{value,at:F.serverTimestamp()});
}
function reactionPicker(){
 let box=el('details',null,'reaction-picker');box.append(el('summary','😊 Reagieren'));
 let choices=el('div',null,'reaction-choices');
 reactionIcons.forEach((icon,i)=>{let b=button(icon,async()=>{await sendReaction(i);box.open=false;});b.title='Reaktion '+icon;b.setAttribute('aria-label','Reaktion '+icon);choices.append(b);});
 box.append(choices);return box;
}
function watch(id){
 enableAudio();clean();lastCall=-1;lastTricks=-1;roomId=id;if(!user.isAnonymous)localStorage.setItem('table:'+user.uid,id);root.replaceChildren(el('p','Tisch wird geladen …'));
 let commandStops=new Map(),viewStop=null;
 stops.push(F.onSnapshot(F.collection(db,'klaberTables',id,'reactions'),snap=>{
  if(roomId!==id)return;
  for(let d of snap.docs){let r=d.data(),at=r.at?.toMillis();if(at)showReaction(d.id,r.value,at);}
  if(view||room?.status==='waiting')render();
 },()=>{}));
 stops.push(()=>{for(let s of commandStops.values())s();if(viewStop)viewStop();});
 stops.push(F.onSnapshot(table(id),s=>{
  if(roomId!==id)return;
  if(!s.exists()||!s.data().players.includes(user.uid)){if(!s.metadata.fromCache){localStorage.removeItem('table:'+user.uid);home();}return;}
  room=s.data();if(room.status==='playing'){
   if(!viewStop)viewStop=F.onSnapshot(ref('klaberTables',id,'views',user.uid),v=>{
    if(roomId===id&&v.exists()){view=v.data();busy=false;render();}
   },showError);
   if(room.owner===user.uid)for(let p of room.players){
    if(p===user.uid||commandStops.has(p))continue;
    let stop=F.onSnapshot(ref('klaberTables',id,'commands',p),c=>{
     if(c.exists()&&!c.metadata.hasPendingWrites)processCommand(id,p).catch(showError);
    },showError);commandStops.set(p,stop);
   }
  }render();
 },showError));
}
async function startGame(reset=false){
 enableAudio();
 let id=roomId,seed=Number(crypto.getRandomValues(new Uint32Array(2))[0])*65536+(crypto.getRandomValues(new Uint32Array(1))[0]&65535);
 await F.runTransaction(db,async tx=>{
  let rs=await tx.get(table(id)),ss=await tx.get(state(id)),t=rs.data();
  if(t.owner!==user.uid||(!reset&&t.status!=='waiting'))throw Error('Spielstart nicht möglich.');
  if(reset&&(!ss.exists()||!replay(ss.data().seed,ss.data().seats,ss.data().events).ended))throw Error('Runde läuft noch.');
  let seats=order(t).map((s,i)=>s||'bot:'+i),g=replay(seed,seats,[]);
  tx.set(state(id),{seed,seats,events:[]});if(!reset)tx.update(table(id),{status:'playing'});
  publish(tx,id,g,seats);
 });
 if(!reset)clearSentInvites(id);
}
function publish(tx,id,g,seats){seats.forEach((p,i)=>{if(!p.startsWith('bot:'))tx.set(ref('klaberTables',id,'views',p),{...g.view(i),seats});});}
async function hostAction(id,p,kind,value,command=null){
 await F.runTransaction(db,async tx=>{
  let r=await tx.get(table(id)),s=await tx.get(state(id));
  let cmd=command?await tx.get(command):null;
  if(!r.exists()||!s.exists()||r.data().owner!==user.uid||r.data().status!=='playing'||(cmd&&!cmd.exists()))return;
  let st=s.data(),index=st.seats.indexOf(p);if(index<0)return;
  let g=replay(st.seed,st.seats,st.events),k=cmd?cmd.data().kind:kind,v=cmd?cmd.data().value:value;
  try{g.action(index,k,v);g.automatic();}catch(e){if(command){tx.delete(command);return;}throw e;}
  tx.update(state(id),{events:[...st.events,index+'|'+k+'|'+v]});publish(tx,id,g,st.seats);
  if(command)tx.delete(command);
 });
}
async function processCommand(id,p){await hostAction(id,p,null,0,ref('klaberTables',id,'commands',p));}
async function send(k,v){
 if(offline){offline.action(0,k,v);offline.automatic();view=offline.view(0);render();return;}
 if(busy)return;busy=true;
 try{
  if(room.owner===user.uid)await hostAction(roomId,user.uid,k,v);
  else await F.setDoc(ref('klaberTables',roomId,'commands',user.uid),{kind:k,value:v});
 }finally{busy=false;}
}
async function clearSentInvites(id){
 if(!user||user.isAnonymous)return;
 try{
  const snap=await F.getDocsFromServer(F.query(F.collection(db,'klaberInvites'),F.where('from','==',user.uid)));
  for(const d of snap.docs){const data=d.data();if(data.table===id)removeInvite({...data,id:d.id,createdAt:data.createdAt?.toMillis()}).catch(()=>{});}
 }catch{}
}
async function leave(){
 let id=roomId;if(!id){home();return;}
 if(room.owner===user.uid){
  if(!confirm('Tisch für alle schließen?'))return;
  let batch=F.writeBatch(db);for(let p of room.players){batch.delete(ref('klaberTables',id,'views',p));batch.delete(ref('klaberTables',id,'commands',p));}
  for(let p of room.players){batch.delete(ref('klaberTables',id,'guests',p));batch.delete(ref('klaberTables',id,'reactions',p));}
  batch.delete(state(id));batch.delete(table(id));await batch.commit();clearSentInvites(id);
 }else{
  await F.runTransaction(db,async tx=>{let r=table(id),s=await tx.get(r),t=s.data();
   if(t.status!=='waiting')throw Error('Spiel läuft bereits.');
   let players=t.players.filter(p=>p!==user.uid);
   if(t.seatOrder)tx.update(r,{players,seatOrder:order(t).map(p=>p===user.uid?'':p)});else tx.update(r,{players});
  });
 }
 if(user.isAnonymous){try{await F.deleteDoc(guestRef(id));}catch{}}
 try{await F.deleteDoc(ref('klaberTables',id,'reactions',user.uid));}catch{}
 localStorage.removeItem('table:'+user.uid);home();
}
function startOffline(){
 enableAudio();clean();lastCall=-1;lastTricks=-1;let seed=Math.floor(Math.random()*2**48);offline=replay(seed,['local','bot:1','bot:2','bot:3'],[]);view=offline.view(0);render();
}
let names=new Map(),photos=new Map(),characters=new Map();
let guestStops=new Map();
function loadNames(players){
 const id=roomId;
 for(let p of players){if(!p||p.startsWith('bot:')||p===user?.uid||names.has(p))continue;
  names.set(p,'Spieler');
  const listen=F.onSnapshot(ref('klaberProfiles',p),s=>{
   if(roomId!==id||!s.exists())return;let data=s.data();names.set(p,data.name);photos.set(p,data.photo);characters.set(p,storedCharacter(data));render();
  },()=>{});guestStops.set('profile:'+p,listen);
  const guest=F.onSnapshot(ref('klaberTables',id,'guests',p),g=>{
   if(roomId!==id||!g.exists())return;let data=g.data();names.set(p,data.name+' · GAST');characters.set(p,storedCharacter(data));render();
  },()=>{});guestStops.set('guest:'+p,guest);
 }
}
function tableCharacter(p,i){if(p==='local'||p===user?.uid)return ownCharacter();if(p?.startsWith('bot:'))return [3,1,2,0][i];return characters.get(p)??0;}
function playerName(p,i){return p==='local'||p===user?.uid? (user?.isAnonymous?guestName+' · GAST':'Du'):p?.startsWith('bot:')?'KI '+(i===2?'Partner':i):p?names.get(p)||'Spieler':'Frei';}
function avatar(p,i){return tableCharacter(p,i);}
function suitIcon(s){
 const ns='http://www.w3.org/2000/svg',svg=document.createElementNS(ns,'svg');
 svg.setAttribute('viewBox','0 0 32 32');svg.setAttribute('aria-hidden','true');
 const shapes=[
  '<path d="M7 13 Q16 7 25 13 L23 23 Q16 32 9 23Z"/><path d="M5 10 Q16 3 27 10 L26 15 Q16 11 6 15Z" fill="#493522"/><path d="M14 7 L16 1 L19 2 L18 8Z" fill="#493522"/>',
  '<path d="M16 2 Q32 11 24 22 Q20 28 16 26 Q8 28 5 19 Q1 10 16 2Z"/><path d="M16 5 L16 31" stroke="#d7cc9d" stroke-width="2"/>',
  '<path d="M13 5 Q16 0 19 5 L19 7 Q26 9 26 19 L29 23 L3 23 L6 19 Q6 9 13 7Z"/><circle cx="16" cy="27" r="3"/>',
  '<path d="M16 29 C-5 15 3 -2 16 8 C29 -2 37 15 16 29Z"/>'
 ];
 svg.innerHTML=shapes[s];svg.style.fill='currentColor';return svg;
}
function card(c,click,disabled=false){
 let s=c>>3,r=c%8,b=el(click?'button':'div',null,'card shared-card');
 b.style.backgroundImage='url("assets/deck/suit-'+s+'.webp")';
 b.style.backgroundPosition=(r*100/7)+'% 0';
 b.setAttribute('aria-label',ranks[r]+' '+suits[s]);
 if(click){b.disabled=disabled;b.onclick=()=>Promise.resolve(click()).catch(showError);}
 else b.setAttribute('role','img');
 return b;
}
function tableVisual(seats,v,my){
 let t=el('div',null,'table'),coords=[[50,70],[34,50],[50,30],[66,50]];
 for(let i=0;i<4;i++){let p=seats[(i+my)%4],s=el('div',null,'seat s'+i+(v?.turn===((i+my)%4)?' active':''));
  let img=el('img');let photo=p===user?.uid?profile?.photo:photos.get(p);img.src=photo&&!photo.startsWith('avatar:')?'data:image/jpeg;base64,'+photo:'assets/player_'+avatar(p,(i+my)%4)+'.webp';s.append(img,el('div',playerName(p,i),'seat-name'));
  if(v){s.append(el('small',i%2===0?'Dein Team':'Gegner','seat-team'));}
  if(v?.bidder===((i+my)%4)&&v.trump>=0){let mark=el('span',null,'trump-mark');mark.title='Trumpf gewählt: '+suits[v.trump];mark.append(suitIcon(v.trump));s.append(mark,el('small','Trumpf gewählt','trump-seat-label'));}
  let reaction=reactions.get(p);if(reaction&&reaction.until>Date.now())s.append(el('span',reactionIcons[reaction.value],'seat-reaction'));
  t.append(s);
 }
 let leading=v?(v.visual?v.winner:leadingSeat(v.table,v.leader,v.trump)):-1;
 if(v)for(let j=0;j<v.table.length;j++){
  let seat=(v.leader+j-my+4)%4,wrap=el('div',null,'on-table');wrap.style.left=coords[seat][0]+'%';wrap.style.top=coords[seat][1]+'%';wrap.classList.add('played-card','from-'+seat);
  if(v.visual){
   wrap.classList.add('completed-trick');
   let target=(v.winner-my+4)%4,dx=coords[target][0]-coords[seat][0],dy=coords[target][1]-coords[seat][1];
   wrap.style.setProperty('--collect-x',dx*2+'px');wrap.style.setProperty('--collect-y',dy*2+'px');
  }
  if((v.leader+j)%4===leading){
   wrap.classList.add('leading-card');
   wrap.append(el('span',v.visual?'Stich gewonnen':'Führt','lead-badge'));
  }
  wrap.append(card(v.table[j]));t.append(wrap);
 }return t;
}
function syncPlayFrames(){
 if(!view||!Array.isArray(view.history))return;
 let history=view.history, current=view.table.length===4?[]:view.table;
 let target=history.length*4+current.length;
 if(playedCount===null){playedCount=target;return;}
 if(target<playedCount||animating&&target<frameTarget){
  clearTimeout(frameTimer);animating=false;playFrame=null;playedCount=target;return;
 }
 if(animating||target===playedCount)return;
 animating=true;frameTarget=target;
 const step=()=>{
  if(playedCount>=frameTarget){
   animating=false;playFrame=null;frameTimer=null;if(view)render();return;
  }
  let index=playedCount++, h=Math.floor(index/4), n=index%4+1;
  let entry=view.history[h], cards=entry?entry.cards:view.table;
  if(!cards||cards.length<n){animating=false;playFrame=null;playedCount=frameTarget;if(view)render();return;}
  playFrame={table:cards.slice(0,n),leader:entry?entry.leader:view.leader,
   visual:n===4&&!!entry,winner:entry?.winner??-1,points:entry?.points??0};
  if(n===4&&!muted){snapSound.currentTime=0;snapSound.play().catch(()=>{});}
  render();frameTimer=setTimeout(step,n===4?1450:520);
 };
 frameTimer=setTimeout(step,30);
}
function showTrickHistory(v,seats){
 let dialog=el('dialog',null,'trick-dialog history-dialog');
 dialog.append(el('h2','Stichübersicht'),el('p','Kartenpunkte je Stich, einschließlich der 10 Punkte für den letzten Stich.'));
 let list=el('div',null,'history-tricks');
 (v.history||[]).forEach((h,i)=>{
  let row=el('section',null,'history-trick');
  row.append(el('h3','Stich '+(i+1)),el('p',playerName(seats[h.winner],h.winner)+' · '+h.points+' Punkte','winner'));
  let cards=el('div',null,'trick-cards');
  h.cards.forEach((c,j)=>{
   let p=(h.leader+j)%4, item=el('div',null,'trick-card');
   item.append(card(c),el('small',playerName(seats[p],p)));cards.append(item);
  });row.append(cards);list.append(row);
 });
 dialog.append(list,button('Schließen',()=>dialog.close()));
 dialog.addEventListener('close',()=>dialog.remove(),{once:true});document.body.append(dialog);dialog.showModal();
}
function showLastTrick(v,seats,my){
 let dialog=el('dialog',null,'trick-dialog');
 dialog.append(el('h2','Letzter Stich'));
 let cards=el('div',null,'trick-cards');
 v.lastTrick.forEach((c,j)=>{
  let p=(v.lastLeader+j)%4, item=el('div',null,'trick-card');
  item.append(card(c),el('small',playerName(seats[p],p)+(p===v.winner?' · Stich':''),
   p===v.winner?'winner':''));
  cards.append(item);
 });
 dialog.append(cards,button('Schließen',()=>dialog.close()));
 dialog.addEventListener('close',()=>dialog.remove(),{once:true});
 document.body.append(dialog);dialog.showModal();
}
function render(){
 if(view&&room?.status!=='waiting'){
  document.body.classList.add('kp-mode');document.body.classList.remove('game-mode');
  const seats=offline?['local','bot:1','bot:2','bot:3']:view.seats,my=offline?0:seats.indexOf(user.uid);
  if(my<0)return;
  if(!offline)loadNames(seats);
  KlaberPremium.render(root,{view,key:roomId||'offline',my,names:seats.map((p,i)=>p.startsWith('bot:')?['Du','KI 1','Partner','KI 2'][(i-my+4)%4]:playerName(p,i)),restart:!!offline||room?.owner===user?.uid,
   photos:seats.map(p=>p===user?.uid?profile?.photo:photos.get(p)),characters:seats.map(tableCharacter),reactions:seats.map(p=>{const r=reactions.get(p);return r&&r.until>Date.now()?reactionIcons[r.value]:null;})},
   {send,restart:()=>offline?startOffline():startGame(true).catch(showError),leave:()=>offline?home():room?.owner===user?.uid?leave().catch(showError):home(),react:i=>sendReaction(i).catch(showError),volume:(m,x)=>{localStorage.setItem('klaber-music',m);localStorage.setItem('klaber-sfx',x);muted=m===0&&x===0;document.querySelector('#sound').textContent=muted?'♫':'♪';}});
  return;
 }
 document.body.classList.remove('kp-mode');
 document.body.classList.toggle('game-mode',!!view);
 root.replaceChildren();
 if(room?.status==='waiting'){
  let a=order(room),my=a.indexOf(user.uid);if(my<0)my=0;loadNames(a);
  root.append(el('h2','Spieltisch'),tableVisual(a,null,my));
  let panel=el('section',null,'panel');panel.append(el('p',room.players.length+' / 4 Spieler · Partner sitzen gegenüber'));
  a.forEach((p,i)=>{if(!p)panel.append(actions(button('Platz '+(i+1)+' wählen',()=>moveSeat(i))));});
  let code=el('input');code.readOnly=true;code.value=roomId;
  let link='https://balaz-klaber.firebaseapp.com/invite?table='+encodeURIComponent(roomId);
  let whatsapp=el('a','Über WhatsApp einladen','button');whatsapp.href='https://wa.me/?text='+encodeURIComponent('Komm an meinen Magyar Kláber Tisch! '+link);whatsapp.target='_blank';whatsapp.rel='noopener';
  panel.append(actions(code,button('Einladungslink kopieren',()=>navigator.clipboard.writeText(link)),whatsapp));
  if(user.isAnonymous){
   let n=el('input');n.value=guestName;n.placeholder='Gastname';
   panel.append(actions(n,button('Gastname ändern',()=>saveGuestName(n.value))));panel.append(characterPicker(guestCharacter,saveGuestCharacter));
  }else if(room.owner===user.uid)panel.append(actions(button('Online-Spieler einladen',showOnline)));
  panel.append(reactionPicker());
  panel.append(actions(button('Spielregeln',()=>{location.href='/rules.html?table='+encodeURIComponent(roomId);})));
  if(room.owner===user.uid)panel.append(actions(button('Spiel starten · freie Plätze mit KI',()=>startGame()),el('small','Tischleitung muss geöffnet bleiben.')));
  panel.append(actions(button('Tisch verlassen',leave)));root.append(panel);return;
 }
 if(!view){root.append(el('p','Spielstand wird geladen …'));return;}
 if(!muted&&view.callSeq>0&&view.callSeq!==lastCall){try{speechSynthesis.cancel();speechSynthesis.speak(new SpeechSynthesisUtterance(view.callText));}catch{}}
 if(!Array.isArray(view.history)&&!muted&&lastTricks>=0&&view.tricks>lastTricks){snapSound.currentTime=0;snapSound.play().catch(()=>{});}
 lastCall=view.callSeq;
 syncPlayFrames();
 if(!Array.isArray(view.history)&&lastTricks>=0&&view.tricks>lastTricks&&view.lastTrick.length===4){
  shownTrick={table:[...view.lastTrick],leader:view.lastLeader,visual:true,winner:view.winner};
  clearTimeout(trickTimer);
  trickTimer=setTimeout(()=>{shownTrick=null;trickTimer=null;if(view)render();},1600);
 }
 lastTricks=view.tricks;
 let seats=offline?['local','bot:1','bot:2','bot:3']:view.seats,my=offline?0:seats.indexOf(user.uid);
 if(my<0)return;
 if(!offline)loadNames(seats);
 let displayedScores=(shownTrick||animating||playFrame)&&lastScores?lastScores:view.scores;
 if(!shownTrick&&!animating&&!playFrame)lastScores=[...view.scores];
 let score=el('div',null,'score');
  let phase=el('div',null,'phase');phase.append(el('small','SPIELPHASE'),el('h2',view.ended?'Runde beendet':view.bidding?'Reizen':'Spiel'));
  let points=el('div',null,'score-points');points.append(el('small','PUNKTE'),el('strong',displayedScores[my%2]+' : '+displayedScores[1-my%2]));
  score.append(phase,points);root.append(score);
 let info=el('div',null,'game-info');
 if(view.trump>=0){let trump=el('span',null,'trump-info');trump.append(suitIcon(view.trump),el('span','Trumpf · '+suits[view.trump]));info.append(trump);
  let chooser=el('span','Gewählt von: '+playerName(seats[view.bidder],view.bidder),'trump-chooser');
  info.append(chooser);}
 if(view.tricks>0)info.append(button('Letzter Stich',()=>showLastTrick(view,seats,my)));
 if(view.history?.length)info.append(button('Stichübersicht · '+view.history.length,()=>showTrickHistory(view,seats)));
 info.append(reactionPicker());
 root.append(info);
 let grid=el('div',null,'game-grid'),left=el('section',null,'table-area'),right=el('section',null,'panel game-controls');
 let tableView=playFrame?{...view,...playFrame}:shownTrick?{...view,...shownTrick}:view;
 left.append(tableVisual(seats,tableView,my));
 let leading=tableView.visual?tableView.winner:leadingSeat(tableView.table,tableView.leader,tableView.trump);
 if(leading>=0&&!tableView.visual){
  let lead=el('div','Im Stich vorne · '+playerName(seats[leading],leading),'lead-status');
  lead.setAttribute('aria-live','polite');left.append(lead);
 }
 if(tableView.visual){
  let notice=el('div','Stich für '+playerName(seats[tableView.winner],tableView.winner)+(playFrame?' · '+playFrame.points+' Punkte':''),'trick-notice');
  left.append(notice);
 }
 grid.append(left,right);root.append(grid);
 if(playFrame||animating||shownTrick){
  let actor=playFrame&&!playFrame.visual?(playFrame.leader+playFrame.table.length-1)%4:-1;
  right.append(el('p',actor>=0?playerName(seats[actor],actor)+' spielt …':'Stich wird eingesammelt …','turn-status'));right.inert=true;return;
 }
 if(view.ended){
  let won=(view.scores[my%2]>view.scores[1-my%2]);right.append(el('h3',view.redeal?'Neu geben':view.scores[0]===view.scores[1]?'Unentschieden':won?'Dein Team gewinnt!':'Gegnerteam gewinnt!'));
  if(!view.redeal){
   right.append(el('p','Endstand · '+view.scores[my%2]+' : '+view.scores[1-my%2],'final-score'));
  }
  if(offline)right.append(actions(button('Neue Runde',startOffline)));
  else if(room.owner===user.uid)right.append(actions(button('Neue Runde',()=>startGame(true))));
 }else{
  right.append(el('p',view.turn===my?'Du bist am Zug':'Am Zug: '+playerName(seats[view.turn],view.turn),'turn-status'));
  if(view.callSeq>0&&view.callSeat>=0&&view.callText){
   let call=el('p',null,'last-call');
   call.append(el('small','Letzter Ruf'),el('strong',playerName(seats[view.callSeat],view.callSeat)+' · '+view.callText));
   right.append(call);
  }
  if(view.bidding){
   let bids=el('div',null,'bid-history');
   for(let b of view.bidHistory||[]){
    let label=playerName(seats[b.seat],b.seat)+' · '+(b.value?suits[b.value-1]:'Passe');
    bids.append(el('span',label,b.value&&b.seat===view.bidder?'best-bid':''));
   }
   if(view.bid>0)bids.prepend(el('strong','Höchstes Gebot · '+playerName(seats[view.bidder],view.bidder)+' · '+suits[view.bid-1]));
   if(bids.childNodes.length)right.append(bids);
  }
  if(view.bidding&&view.turn===my){
   let bids=el('div',null,'bid-options');
   for(let i=view.bid+1;i<=4;i++)bids.append(button(i+' · '+suits[i-1],()=>send('B',i)));
   bids.append(button('Passen',()=>send('B',0)));right.append(bids);
  }
  if(view.canMeld)right.append(actions(button('Terz / Quart / Quint melden',()=>send('D',0))));
  if(view.canBella)right.append(actions(button('Bella!',()=>send('E',0))));
  if(view.canKontra)right.append(actions(button(['Kontra','Rekontra','Subkontra','Hirschkontra'][view.level],()=>send('K',0))));
  right.append(el('h3',view.bidding?'Deine Karten · Reizen':'Deine Karten'));
  if(view.bidding)right.append(el('p',view.hand.length+' Karten · Rest nach Trumpfwahl','hand-hint'));
  if(!view.bidding&&view.turn===my)right.append(el('p','Hervorgehobene Karten kannst du spielen.','hand-hint'));
  let hand=el('div',null,'hand'+(view.bidding?' bidding-hand':''));
  let cards=view.bidding?[...view.hand].sort((a,b)=>(a>>3)-(b>>3)||a%8-b%8):view.hand;
  cards.forEach((c,i)=>{
   let tile=view.bidding?card(c):card(c,()=>send('P',c),!view.legal.includes(c));
   let offset=i-(view.hand.length-1)/2;tile.style.setProperty('--tilt',offset*1.1+'deg');tile.style.setProperty('--lift',Math.abs(offset)*.65+'px');hand.append(tile);
  });right.append(hand);
 }
 right.append(actions(button(offline?'Hauptmenü':'Zum Online-Menü · Platz behalten',home)));
 if(!offline&&view.ended&&room.owner===user.uid)right.append(actions(button('Tisch schließen',leave)));
}
async function init(){
 try{
  let config=await fetch('/__/firebase/init.json');if(!config.ok)throw Error('Konfiguration fehlt');
  let cfg=await config.json();
  // Firebase Hosting serves the Auth helpers on the same origin as the app.
  if(location.hostname==='balaz-klaber.web.app'||location.hostname==='balaz-klaber.firebaseapp.com'){
   cfg.authDomain=location.hostname;
  }
  let base='https://www.gstatic.com/firebasejs/11.6.1/';
  let [app,a,f]=await Promise.all([import(base+'firebase-app.js'),import(base+'firebase-auth.js'),import(base+'firebase-firestore.js')]);
  Auth=a;F=f;let instance=app.initializeApp(cfg);auth=a.getAuth(instance);db=f.getFirestore(instance);ready=true;
  if(sessionStorage.getItem('klaber-login')){
   sessionStorage.removeItem('klaber-login');
   a.getRedirectResult(auth).then(result=>{
    if(!result&&!auth.currentUser){
     sessionStorage.setItem('klaber-login-fallback','1');
     if(!offline&&!roomId)home();
     showError(Error('Anmeldung wurde nicht abgeschlossen. Versuche die Anmeldung im Fenster.'));
    }else sessionStorage.removeItem('klaber-login-fallback');
   }).catch(e=>{sessionStorage.setItem('klaber-login-fallback','1');showError(e);});
  }
  a.onAuthStateChanged(auth,async u=>{
   user=u;profile=null;if(u)sessionStorage.removeItem('klaber-login-fallback');
   if(u?.isAnonymous){profile={name:guestName,guest:true,character:guestCharacter};}
   else if(u){try{let s=await F.getDoc(ref('klaberProfiles',u.uid));if(s.exists())profile=s.data();}catch(e){showError(e);return;}}
   setupPresence();
   if(!offline&&!roomId)home();
  });
 }catch{ready=false;}
}
function enableAudio(){const m=Number(localStorage.getItem('klaber-music')??.35),x=Number(localStorage.getItem('klaber-sfx')??.8);muted=m===0&&x===0;KlaberPremium.setVolume(m,x);KlaberPremium.resume();document.querySelector('#sound').textContent=muted?'♫':'♪';}
document.querySelector('#sound').onclick=()=>{if(muted){localStorage.setItem('klaber-music',.35);localStorage.setItem('klaber-sfx',.8);enableAudio();}else{muted=true;localStorage.setItem('klaber-music',0);localStorage.setItem('klaber-sfx',0);KlaberPremium.setVolume(0,0);document.querySelector('#sound').textContent='♫';try{speechSynthesis.cancel();}catch{}}};
document.addEventListener('visibilitychange',()=>{if(document.hidden)KlaberPremium.pause();else if(!muted)KlaberPremium.resume();});

home();init();
if('serviceWorker' in navigator)navigator.serviceWorker.register('./sw.js?v=20261218-19').catch(()=>{});
