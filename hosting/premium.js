/* Shared game presentation, used unchanged by web and Android. */
(function(){
'use strict';
const suits=['Eichel','Blatt','Schellen','Herz'],ranks=['7','8','9','10','Unter','Ober','König','Ass'],symbols=['♣','❧','●','♥'];
const normal=[0,1,2,6,3,4,5,7],trumpRanks=[0,1,6,4,2,7,3,5],emoji=['😂','👍','😮','😎','👏','❤️','🍻','🖕','💩'];
function suitBadge(i,cls){let a=el('span',cls+' icon');a.style.backgroundPosition=(i*100/3)+'% 0';a.title=suits[i];a.setAttribute('aria-label',suits[i]);return a;}
const nameMeld=n=>({3:'Terz',4:'Quart',5:'Quint',6:'Sixt'}[n]||n+'er Folge');
const el=(tag,cls,txt)=>{const a=document.createElement(tag);if(cls)a.className=cls;if(txt!=null)a.textContent=txt;return a;};
const btn=(txt,fn,cls='')=>{let b=el('button',cls,txt);b.type='button';b.onclick=fn;return b;};
let stage=0,musicVol=.35,sfxVol=.8,enabled=false,paused=false,deck=null,nextDeck=null,fading=null,mixTimer=null,request=0;
const tracks=['cafe','play','final'];
const CALL_MS=3000;
const liveEffects=new Set();
function playEffect(src,volume){let a=new Audio(src);a.volume=volume;liveEffects.add(a);a.onended=()=>liveEffects.delete(a);a.play().catch(()=>liveEffects.delete(a));}
function stopEffects(){for(let a of liveEffects)a.pause();liveEffects.clear();}
const originalCharacters=[null,1,2,0];
const characterIndex=n=>Number.isInteger(n)&&n>=0&&n<4?n:null;
setInterval(()=>{if(!paused&&enabled&&musicVol&&deck&&!nextDeck&&!fading){let a=deck.audio;if(Number.isFinite(a.duration)&&a.duration-a.currentTime<.74&&a.currentTime>1)setMusic(deck.track,true);}},80);
function makeDeck(i){const a=new Audio('assets/music/'+tracks[i]+'.ogg');a.preload='auto';a.loop=true;a.volume=0;return a;}
function stopDeck(a){if(a){a.pause();a.removeAttribute('src');a.load();}}
function setMusic(i,force=false){
 stage=i;if(!enabled||paused||!musicVol)return;
 if(deck&&deck.track===i&&!force){deck.audio.play().catch(()=>{});return;}
 if(nextDeck?.track===i)return;
 let generation=++request;if(nextDeck){stopDeck(nextDeck.audio);nextDeck=null;}
 let a=makeDeck(i);let item={track:i,audio:a};nextDeck=item;
 a.play().then(()=>{if(generation!==request){stopDeck(a);return;}
  clearInterval(mixTimer);if(fading){stopDeck(fading.audio);fading=null;}let old=deck, start=performance.now(), initial=old?old.audio.volume:0;
  deck=item;fading=old;nextDeck=null;mixTimer=setInterval(()=>{let p=Math.min(1,(performance.now()-start)/700);
   a.volume=musicVol*Math.sin(p*Math.PI/2);if(old)old.audio.volume=initial*Math.cos(p*Math.PI/2);
   if(p===1){clearInterval(mixTimer);mixTimer=null;if(old)stopDeck(old.audio);fading=null;}
  },30);
 }).catch(()=>{if(nextDeck===item)nextDeck=null;});
}
function setVolume(m,s){musicVol=Math.max(0,Math.min(1,m));sfxVol=Math.max(0,Math.min(1,s));enabled=musicVol>0||sfxVol>0;
 if(!sfxVol){stopEffects();try{window.speechSynthesis?.cancel();}catch{}if(window.KlaberNative)window.KlaberNative.stopSpeech?.();}
 if(!musicVol){pauseMusic();paused=false;}else if(deck){deck.audio.volume=musicVol;deck.audio.play().catch(()=>{});}else setMusic(stage);
}
function pauseMusic(){++request;clearInterval(mixTimer);mixTimer=null;stopDeck(deck?.audio);stopDeck(nextDeck?.audio);stopDeck(fading?.audio);deck=nextDeck=fading=null;paused=true;}
function resumeMusic(){paused=false;setMusic(stage);}
function sound(type,words){
 if(!enabled||!sfxVol||paused)return;
 if(type==='snap'){playEffect('assets/trick_snap.wav',sfxVol*.75);}
 else if(type==='call'&&words){
  if(window.KlaberNative){window.KlaberNative.speak(words);return;}
  try{const u=new SpeechSynthesisUtterance(words);u.lang='de-DE';u.volume=sfxVol;window.speechSynthesis.speak(u);}catch{}
 }else if(type==='win'||type==='meld'||type==='kontra'){
  try{playEffect('assets/music/'+(type==='kontra'?'kontra':type==='win'?'win':'meld')+'.ogg',sfxVol*.65);}catch{}
 }
}
function card(id,click,cls=''){
 const r=id%8,s=id>>3;
 let a=el(click?'button':'div','kp-card '+cls);
 a.style.backgroundImage='url("assets/deck/suit-'+s+'.webp")';a.style.backgroundPosition=(r*100/7)+'% 0';
 a.setAttribute('aria-label',suits[s]+' '+ranks[r]);a.title=suits[s]+' '+ranks[r];
 if(click){a.type='button';a.onclick=click;}return a;
}
function strength(c,lead,t){return (c>>3)===t?100+trumpRanks[c%8]:(c>>3)===lead?20+normal[c%8]:0;}
function leadSeat(v){if(!v.table?.length||v.trump<0)return -1;let best=0;for(let i=1;i<v.table.length;i++)if(strength(v.table[i],v.table[0]>>3,v.trump)>strength(v.table[best],v.table[0]>>3,v.trump))best=i;return (v.leader+best)%4;}
let instance=null;
function unmount(){if(instance){clearTimeout(instance.timer);instance=null;}setMusic(0);}
function render(root,options,callbacks){
 let v=options.view;
 if(!instance||instance.root!==root||instance.key!==options.key||v.tricks<instance.tricks||v.callSeq<instance.callSeq){
  if(instance)clearTimeout(instance.timer);
  root.replaceChildren();let shell=el('section','kp'),scene=el('div','kp-scene'),ui=el('div','kp-ui'),overlay=el('div','kp-overlay');
  shell.append(scene,ui,overlay);root.append(shell);
  instance={root,key:options.key,shell,ui,overlay,queue:[],timer:null,active:null,melds:0,result:false,tricks:0,callSeq:0,lastPlay:-1,lastHand:'',busy:false};
 }
 let st=instance;st.options=options;st.cb=callbacks;
 let newCall=v.callSeq!==st.callSeq;
 // A host may process several bot calls in one snapshot. Replay every public call,
 // not only the last one. Old hosts still expose bidHistory and the final call.
 if(newCall){
  let calls=Array.isArray(v.callHistory)?v.callHistory.filter(c=>c.seq>st.callSeq):[];
  if(!Array.isArray(v.callHistory)){
   calls=(v.bidHistory||[]).slice(st.bids||0).map(b=>({seat:b.seat,text:b.value?b.value+' · '+suits[b.value-1]:'Passe'}));
   if(v.callSeat>=0&&v.callText&&!calls.some(c=>c.seat===v.callSeat&&(c.text===v.callText||c.text.endsWith(' · '+v.callText))))calls.push({seat:v.callSeat,text:v.callText});
  }
  if(!st.callSeq&&v.tricks>0)calls=calls.slice(-1);
  for(const c of calls)if(c.seat>=0&&c.seat<4&&c.text)st.queue.push({kind:'call',data:c});
 }
 st.bids=(v.bidHistory||[]).length;st.callSeq=v.callSeq;
 // Only public, explicitly declared melds are exposed by the engine.
 for(const h of (v.meldHistory||[]).slice(st.melds)){st.queue.push({kind:'meld',data:h});}
 st.melds=(v.meldHistory||[]).length;
 if(v.meldResult&&!st.result){st.result=true;if(v.meldResult.reason!=='none')st.queue.push({kind:'result',data:v.meldResult});}
 for(const h of (v.history||[]).slice(st.tricks))st.queue.push({kind:'trick',data:h});
 st.tricks=v.tricks;if(v.ended&&!st.ended&&!v.redeal)sound('win');st.ended=v.ended;
 if(newCall||st.oldHand!==JSON.stringify(v.hand)||st.oldTurn!==v.turn)st.busy=false;
 if(st.lastHand!==v.hand.join(',')&&(st.lastHand===''||st.wasBidding&&!v.bidding))st.dealUntil=Date.now()+650;st.lastHand=v.hand.join(',');st.wasBidding=v.bidding;st.oldHand=JSON.stringify(v.hand);st.oldTurn=v.turn;
 setMusic(v.bidding?0:v.ended||v.tricks>=6||v.level>=1?2:1);
 draw(st);advance(st);
}
function action(st,k,n){
 if(st.active||st.queue.length||st.busy)return;
 st.busy=true;draw(st);
 Promise.resolve(st.cb.send(k,n)).catch(e=>{st.busy=false;draw(st);alert(e.message||e);});
 setTimeout(()=>{if(instance===st&&st.busy){st.busy=false;draw(st);}},1800);
}
function showPanel(st,title,body){st.overlay.replaceChildren();let box=el('div','kp-modal');box.append(el('h2','',title),body);st.overlay.append(box);st.overlay.classList.add('open');return box;}
function closePanel(st){st.overlay.replaceChildren();st.overlay.classList.remove('open');}
function advance(st){
 if(instance!==st||st.active||!st.queue.length||st.manual)return;
 const item=st.queue.shift();st.active=item;
 if(item.kind==='call')st.call={...item.data,until:Date.now()+CALL_MS};
 draw(st);
 const {view:v,names}=st.options;let time=3000;
 if(item.kind==='call'){
  closePanel(st);time=CALL_MS;if(/KONTRA/i.test(item.data.text))sound('kontra');sound('call',item.data.text);
 }else if(item.kind==='meld'){
  const wrap=el('div','kp-melds');for(const m of item.data.sequences){
   const line=el('div','kp-meld-line');line.append(el('strong','',nameMeld(m.length)+' · '+suits[m.suit]+' bis '+ranks[m.high]+(m.suit===v.trump?' · Trumpf':'')));
   let cards=el('div','kp-reveal-cards');m.cards.forEach(c=>cards.append(card(c)));line.append(cards,el('small','',m.points+' mögliche Punkte'));wrap.append(line);}
  showPanel(st,names[item.data.seat]+(names[item.data.seat]==='Du'?' meldest':' meldet'),wrap);
 }else if(item.kind==='result'){
  showPanel(st,'Meldungen entschieden',comparison(st,item.data));time=4200;sound('meld');
 }else{
  closePanel(st);time=2520;sound('snap');
 }
 st.timer=setTimeout(()=>{if(instance!==st)return;st.active=null;st.call=null;closePanel(st);draw(st);advance(st);},time);
}
function comparison(st,r){
 const {view:v,names,my}=st.options;let wrap=el('div','kp-comparison');
 const desc={only:'Nur dieses Team hat gemeldet.',length:'Die längere Folge gewinnt.',height:'Bei gleicher Länge gewinnt die höhere Folge.',trump:'Gleiche Länge und Höhe – Trumpf gewinnt.',tie:'Gleiche Länge und Höhe, kein Trumpf-Vorteil. Beide Teams erhalten 0 Punkte.'};
 let title=r.winner<0?'Keine Meldung gewinnt':r.winner===my%2?'Dein Team gewinnt':'Gegnerteam gewinnt';
 wrap.append(el('h3','',title),el('p','',desc[r.reason]||''));
 for(let t of [my%2,1-my%2]){
  const block=el('div','kp-compare-team'+(r.winner===t?' winning':''));
  block.append(el('strong','',(t===my%2?'Wir':'Gegner')+' · +'+r.points[t]+' Punkte'));
  const all=(v.meldHistory||[]).filter(h=>h.seat%2===t);
  if(!all.length)block.append(el('small','','Keine Meldungen'));
  for(const h of all)for(const m of h.sequences){let row=el('div','kp-compare-row');row.append(el('small','',names[h.seat]+' · '+nameMeld(m.length)+' '+suits[m.suit]+' bis '+ranks[m.high]));let cards=el('div','kp-reveal-cards tiny');m.cards.forEach(c=>cards.append(card(c)));row.append(cards);block.append(row);}
  wrap.append(block);
 }return wrap;
}
function manual(st,title,body){if(st.active||st.queue.length)return;st.manual=true;let box=showPanel(st,title,body);box.append(btn('Schließen',()=>{st.manual=false;closePanel(st);advance(st);},'kp-gold'));}
function history(st){const wrap=el('div','kp-history'),{view:v,names}=st.options;
 if(v.meldResult&&v.meldResult.reason!=='none')wrap.append(comparison(st,v.meldResult));
 for(const h of [...(v.history||[])].reverse()){let row=el('div','kp-history-row');row.append(el('strong','',names[h.winner]+' · '+h.points+' Punkte'));let cards=el('div','kp-reveal-cards');h.cards.forEach(c=>cards.append(card(c)));row.append(cards);wrap.append(row);}
 manual(st,'Stich- und Meldungsübersicht',wrap);
}
function settings(st){
 let body=el('div','kp-settings');[['Musik',musicVol,'music'],['SFX · Sprache & Effekte',sfxVol,'sfx']].forEach(([label,value,key])=>{
 let lab=el('label','',label),slide=el('input');slide.type='range';slide.min='0';slide.max='100';slide.value=Math.round(value*100);slide.oninput=()=>{let x=Number(slide.value)/100;setVolume(key==='music'?x:musicVol,key==='sfx'?x:sfxVol);st.cb.volume?.(musicVol,sfxVol);};lab.append(slide);body.append(lab);
 });body.append(btn('Alles stummschalten',()=>{setVolume(0,0);st.cb.volume?.(0,0);body.querySelectorAll('input').forEach(slide=>slide.value=0);},'kp-gold'));body.append(btn('Tisch verlassen',()=>{st.manual=false;closePanel(st);st.cb.leave();}));manual(st,'Einstellungen',body);
}
function reaction(st){let body=el('div','kp-reactions');emoji.forEach((e,i)=>body.append(btn(e,()=>{st.manual=false;closePanel(st);st.cb.react?.(i);})));manual(st,'Reagieren',body);}
function photo(raw){if(typeof raw!=='string'||!raw)return null;let src;if(/^avatar:[0-3]$/.test(raw))src='assets/player_'+raw.slice(-1)+'.webp';else if(/^[A-Za-z0-9+/=]+$/.test(raw))src='data:image/jpeg;base64,'+raw;else if(/^data:image\/(?:jpeg|png|webp);base64,[A-Za-z0-9+/=]+$/.test(raw))src=raw;else return null;let i=el('img','kp-photo');i.src=src;i.alt='';return i;}
function draw(st){
 const {view:v,names,my,reactions=[],photos=[],characters=[]}=st.options,ui=st.ui;const blocked=!!st.active||st.queue.length>0||st.busy;
 // Keep the original stage intact; replace only the chosen seat artwork.
 const scene=st.shell.querySelector('.kp-scene');
 const selections=Array.from({length:3},(_,i)=>characterIndex(characters[(my+i+1)%4])??originalCharacters[i+1]);
 if(st.sceneKey!==selections.join(',')){
  st.sceneKey=selections.join(',');scene.replaceChildren();
  st.expressions=[];
  selections.forEach((c,i)=>{
   const variant=c===3?3:[[0,1,2],[1,2,0],[2,0,1]].findIndex(a=>a[i]===c);
   if(c!==originalCharacters[i+1]){let layer=el('div','kp-character character-'+(i+1));layer.style.backgroundImage='url(assets/characters/scene-'+variant+'.webp)';scene.append(layer);}
   let face=el('div','kp-expression expression-'+(i+1));face.style.backgroundImage='url(assets/characters/smile-'+variant+'.webp)';st.expressions.push(face);scene.append(face);
  });
 }
 for(let rel=1;rel<=3;rel++){
  const p=(my+rel)%4,smile=st.active?.kind==='trick'&&st.active.data.winner===p||['😂','👍','👏','❤️','🍻','😎'].includes(reactions[p]);
  if(smile)st.expressions[rel-1].classList.add('smiling');else st.expressions[rel-1].classList.remove('smiling');
 }
 ui.replaceChildren();
 let scoreboard=el('div','kp-score');const scoreChanged=st.shownScores!==v.scores.join(',');st.shownScores=v.scores.join(',');scoreboard.append(el('div','kp-score-team'+(scoreChanged?' changed':''),'WIR  '+v.scores[my%2]));
 let center=el('div','kp-trump');center.append(v.trump>=0?suitBadge(v.trump,'kp-suit'):v.bid>0?suitBadge(v.bid-1,'kp-suit'):el('span','kp-suit','♜'),el('small','',v.trump>=0?suits[v.trump]+' · Trumpf':v.bid>0?names[v.bidder]+' · '+suits[v.bid-1]:'Reizen'));
 scoreboard.append(center,el('div','kp-score-team'+(scoreChanged?' changed':''),'GEGNER  '+v.scores[1-my%2]));ui.append(scoreboard);
 for(let rel=1;rel<=3;rel++){
  let p=(my+rel)%4,s=el('div','kp-seat seat-'+rel+(v.turn===p&&!blocked?' active':''));
  let name=el('span','kp-name',names[p]);let img=photo(photos[p]&&!/^avatar:/.test(photos[p])?photos[p]:'avatar:'+(characterIndex(characters[p])??originalCharacters[rel]));if(img)name.prepend(img);if(v.bidder===p&&v.trump>=0)name.append(suitBadge(v.trump,'kp-trump-mark'));
  s.append(name);let r=reactions[p];if(r!=null){let re=el('span','kp-reaction',r);s.append(re);setTimeout(()=>re.remove(),3500);}
  if(st.call?.seat===p&&st.call.until>Date.now()){let call=el('span','kp-call',st.call.text);call.setAttribute('role','status');s.append(call);s.classList.add('speaking');}ui.append(s);
 }
 const trick=st.active?.kind==='trick'?st.active.data:null,table=trick?trick.cards:v.table,leader=trick?trick.leader:v.leader,winner=trick?trick.winner:leadSeat(v);
 if(!v.bidding){let pile=el('div','kp-pile'+(trick?' collecting':''));
  table?.forEach((id,i)=>{const p=(leader+i)%4,rel=(p-my+4)%4,box=el('div','kp-play pos-'+rel+(p===winner?' leading':''));
  let k=(v.tricks*4+table.length)*32+id;if(k!==st.lastPlay&&i===table.length-1&&!trick){box.classList.add('arrive');st.lastPlay=k;}
  if(trick){let w=(winner-my+4)%4,coords=[['50%','122%'],['-18%','50%'],['50%','-25%'],['118%','50%']],from=[['0','100px'],['-100px','0'],['0','-100px'],['100px','0']];box.style.setProperty('--order',i);box.style.setProperty('--from-x',from[rel][0]);box.style.setProperty('--from-y',from[rel][1]);box.style.setProperty('--to-x',coords[w][0]);box.style.setProperty('--to-y',coords[w][1]);}box.append(card(id));pile.append(box);});ui.append(pile);
 }
 let status=el('div','kp-status');let info=v.ended?'Runde beendet':v.bidding?'Reizen · '+(v.bid?suits[v.bid-1]:'kein Gebot'):'Stich '+Math.min(8,v.tricks+1)+'/8 · ×'+(1<<v.level);
 if(trick)info='Stich für '+names[trick.winner]+' · '+trick.points+' Punkte';
 status.append(el('small','kp-info',info));
 let msg=trick?'Stich wird eingesammelt':v.ended?(v.redeal?'Neu geben':v.scores[0]===v.scores[1]?'Unentschieden':v.scores[my%2]>v.scores[1-my%2]?'Dein Team gewinnt!':'Gegnerteam gewinnt!'):v.turn===my?'Du bist am Zug':names[v.turn]+' ist am Zug';
 if(st.active?.kind==='meld'||st.active?.kind==='result')msg='Meldungen';
 status.append(el('strong','kp-turn'+(v.turn===my&&!blocked?' your-turn':''),msg));ui.append(status);
 let controls=el('div','kp-controls'+(v.bidding?' bidding':''));
 if(v.ended&&!blocked){if(st.options.restart)controls.append(btn('Neue Runde',()=>st.cb.restart(),'kp-gold'));controls.append(btn('Menü',()=>st.cb.leave()));}
 else if(v.bidding&&v.turn===my&&!blocked){for(let i=v.bid+1;i<=4;i++)controls.append(btn(i+' '+suits[i-1],()=>action(st,'B',i),'kp-gold'));controls.append(btn('Passen',()=>action(st,'B',0)));}
 else if(!blocked){if(v.canMeld)controls.append(btn('Melden',()=>action(st,'D',0),'kp-gold'));if(v.canBella)controls.append(btn('Bella!',()=>action(st,'E',0),'kp-gold'));if(v.canKontra)controls.append(btn(['Kontra','Rekontra','Subkontra','Hirschkontra'][Math.min(3,v.level)],()=>action(st,'K',0),'kp-danger'));}
 ui.append(controls);
 let hand=el('div','kp-hand'+(st.dealUntil>Date.now()?' dealing':''));let n=v.hand.length;
 v.hand.forEach((id,i)=>{let legal=!blocked&&!v.bidding&&!v.ended&&v.legal.includes(id),c=card(id,legal?()=>action(st,'P',id):null,legal?'playable':'');
  if(!legal&&!v.bidding&&!v.ended&&v.turn===my&&!blocked)c.classList.add('unavailable');
  let offset=i-(n-1)/2;c.style.setProperty('--x',offset);c.style.setProperty('--abs',Math.abs(offset));c.style.setProperty('--n',n);c.style.zIndex=i+1;hand.append(c);});ui.append(hand);
 let own=el('div','kp-self',names[my]);if(v.bidder===my&&v.trump>=0)own.append(suitBadge(v.trump,'kp-trump-mark'));
 let ownPhoto=photo(photos[my]&&!/^avatar:/.test(photos[my])?photos[my]:'avatar:'+(characterIndex(characters[my])??0));if(ownPhoto)own.prepend(ownPhoto);if(reactions[my]!=null)own.append(el('span','kp-reaction',reactions[my]));ui.append(own);
 if(st.call?.seat===my&&st.call.until>Date.now()){let call=el('span','kp-own-call','Du: '+st.call.text);call.setAttribute('role','status');ui.append(call);}
 let nav=el('nav','kp-nav');nav.append(btn('☺',()=>reaction(st)),btn('▤',()=>history(st)),btn('⚙',()=>settings(st)));nav.children[0].ariaLabel='Reagieren';nav.children[1].ariaLabel='Stichübersicht';nav.children[2].ariaLabel='Einstellungen';ui.append(nav);
}
document.addEventListener('contextmenu',e=>{if(e.target.closest?.('.kp'))e.preventDefault();});
window.KlaberPremium={render,unmount,setVolume,pause:pauseMusic,resume:resumeMusic,setMusic};
})();
