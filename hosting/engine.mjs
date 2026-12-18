// Shared protocol compatible with Android OnlineGame. Card IDs are suit * 8 + rank.
const normal=[0,1,2,6,3,4,5,7], trumpRank=[0,1,6,4,2,7,3,5], points=[0,0,0,10,2,3,4,11];
export const suits=['Eichel','Blatt','Schellen','Herz'], ranks=['7','8','9','10','U','O','K','A'];
const suit=c=>c>>3, rank=c=>c%8;
function check(ok){if(!ok)throw Error('Ungültiger Spielzug');}
export function shuffled(seed){
 let state=(BigInt(seed)^0x5deece66dn)&((1n<<48n)-1n);
 function next31(){state=(state*0x5deece66dn+11n)&((1n<<48n)-1n);return Number(state>>17n);}
 function nextInt(n){if((n&-n)===n)return Math.floor(n*next31()/2147483648);
  let b,v;do{b=next31();v=b%n;}while(b-v+n-1>=2147483648);return v;}
 const deck=Array.from({length:32},(_,i)=>i);
 for(let i=32;i>1;i--){let j=nextInt(i);[deck[i-1],deck[j]]=[deck[j],deck[i-1]];}return deck;
}
export function legal(hand,lead,trump){
 if(lead==null)return [...hand];
 let a=hand.filter(c=>suit(c)===lead);if(a.length)return a;
 a=hand.filter(c=>suit(c)===trump);return a.length?a:[...hand];
}
function strength(c,lead,t){return suit(c)===t?100+trumpRank[rank(c)]:suit(c)===lead?20+normal[rank(c)]:0;}
// Determine the leading seat from the cards already visible on the table.
export function leadingSeat(cards,leader,trump){
 if(!cards.length||trump<0)return -1;
 let best=0,lead=suit(cards[0]);
 for(let i=1;i<cards.length;i++)
  if(strength(cards[i],lead,trump)>strength(cards[best],lead,trump))best=i;
 return (leader+best)%4;
}
function value(c,t){return suit(c)===t&&rank(c)===5?20:suit(c)===t&&rank(c)===2?14:points[rank(c)];}
function melds(hand){
 let out=[];
 for(let s=0;s<4;s++){let start=0;while(start<8){if(!hand.includes(s*8+start)){start++;continue;}
 let end=start;while(end<8&&hand.includes(s*8+end))end++;
 let length=end-start;if(length>=3)out.push({length,high:end-1,s,points:length===3?20:length===4?50:100});start=end;}}
 return out;
}
export function meldResult(teams,trump){
 const cmp=(a,b)=>a.length-b.length||a.high-b.high||Number(a.s===trump)-Number(b.s===trump);
 const max=a=>a.reduce((x,y)=>!x||cmp(y,x)>0?y:x,null);
 const a=max(teams[0]),b=max(teams[1]),c=!a?(b?-1:0):!b?1:cmp(a,b);
 return {winner:c>0?0:c<0?1:-1,reason:!a&&!b?'none':!a||!b?'only':a.length!==b.length?'length':a.high!==b.high?'height':c?'trump':'tie',
 points:teams.map((ms,i)=>((c>0&&i===0)||(c<0&&i===1))?ms.reduce((n,m)=>n+m.points,0):0)};
}
const meldName=m=>({3:'Terz',4:'Quart',5:'Quint',6:'Sixt'}[m.length]||m.length+'er Folge');
export class Game{
 constructor(seed,bots){
  this.seed=seed;this.bots=bots;this.hands=[[],[],[],[]];let deck=shuffled(seed),i=0;
  for(let n of [3,2])for(let p=0;p<4;p++)for(let j=0;j<n;j++)this.hands[p].push(deck[i++]);
  this.bid=0;this.bidder=-1;this.bidding=true;this.turn=0;this.passes=0;this.trump=-1;
  this.ended=false;this.redeal=false;this.tricks=0;this.leader=0;this.table=[];this.lastTrick=[];
  this.winner=-1;this.lastLeader=0;this.score=[0,0];this.bellaPoints=[0,0];this.meldPoints=[0,0];
  this.declared=[false,false,false,false];this.bella=[false,false,false,false];this.eligible=[false,false,false,false];
  this.meldHistory=[];this.meldResult=null;this.history=[];this.bidHistory=[];this.melds=[[],[],[],[]];this.level=0;this.callSeq=0;this.callSeat=-1;this.callText='';this.callHistory=[];
 }
 call(p,s){this.callSeat=p;this.callText=s;this.callHistory.push({seat:p,text:s,seq:++this.callSeq});}
 canKontra(p){return this.trump>=0&&!this.ended&&this.level<4&&p%2===(this.bidder%2+1+this.level)%2;}
 action(p,k,v){
  check(p>=0&&p<4&&!this.ended);
  if(this.bidding){
   check(k==='B'&&p===this.turn&&Number.isInteger(v)&&v>=0&&v<=4&&(v===0||v>this.bid));
   this.bidHistory.push({seat:p,value:v});this.call(p,v?v+' · '+suits[v-1]:'Passe');
   if(v){this.bid=v;this.bidder=p;this.passes=0;}else this.passes++;
   if(v===4||this.passes>=(this.bid?3:4)){
    if(!this.bid){this.ended=true;this.redeal=true;this.bidding=false;return;}
    this.bidding=false;this.trump=this.bid-1;
    this.finishDeal();this.turn=0;return;
   }
   this.turn=(this.turn+1)%4;return;
  }
  if(k==='K'){check(this.canKontra(p));this.level++;this.call(p,['','KONTRA','REKONTRA','SUBKONTRA','HIRSCHKONTRA'][this.level]);return;}
  if(k==='E'){check(this.eligible[p]&&!this.bella[p]);this.bella[p]=true;this.bellaPoints[p%2]+=20;this.call(p,'Bella');return;}
  check(this.turn===p);
  if(k==='D'){check(!this.declared[p]);this.declared[p]=true;this.melds[p]=melds(this.hands[p]);
   if(this.melds[p].length){this.call(p,this.melds[p].map(meldName).join(' · '));this.meldHistory.push({seat:p,sequences:this.melds[p].map(m=>({length:m.length,high:m.high,suit:m.s,points:m.points,cards:Array.from({length:m.length},(_,i)=>m.s*8+m.high-m.length+1+i)}))});}return;}
  check(k==='P');let hand=this.hands[p],lead=this.table.length?suit(this.table[0]):null;
  check(legal(hand,lead,this.trump).includes(v));this.declared[p]=true;hand.splice(hand.indexOf(v),1);this.table.push(v);
  if(this.table.length===4){
   let best=0;for(let i=1;i<4;i++)if(strength(this.table[i],suit(this.table[0]),this.trump)>strength(this.table[best],suit(this.table[0]),this.trump))best=i;
   this.winner=(this.leader+best)%4;this.lastLeader=this.leader;this.lastTrick=[...this.table];this.tricks++;
   const points=this.table.reduce((a,c)=>a+value(c,this.trump),0)+(this.tricks===8?10:0);
   this.score[this.winner%2]+=points;
   this.history.push({leader:this.leader,winner:this.winner,cards:[...this.table],points});
   if(this.tricks===1){
    const teams=[[],[]];this.melds.forEach((a,i)=>teams[i%2].push(...a));
    this.meldResult=meldResult(teams,this.trump);this.meldPoints=this.meldResult.points;
   }
   if(this.tricks===8){this.ended=true;this.turn=-1;return;}
   this.leader=this.winner;this.table=[];this.turn=this.leader;
  }else this.turn=(this.turn+1)%4;
 }
 finishDeal(){
  let deck=shuffled(this.seed);let i=20;
  for(let p=0;p<4;p++)for(let j=0;j<3;j++)this.hands[p].push(deck[i++]);
  for(let p=0;p<4;p++){
   this.hands[p].sort((a,b)=>(suit(a)===this.trump?-1:suit(a))-(suit(b)===this.trump?-1:suit(b))||-(suit(a)===this.trump?trumpRank[rank(a)]:normal[rank(a)])+(suit(b)===this.trump?trumpRank[rank(b)]:normal[rank(b)]));
   this.eligible[p]=this.hands[p].includes(this.trump*8+5)&&this.hands[p].includes(this.trump*8+6);
  }
 }
 automatic(){
  for(let guard=0;guard<200&&!this.ended&&this.bots[this.turn];guard++){
   let p=this.turn;
   if(this.bidding){
    let best=0,bestScore=0;for(let s=0;s<4;s++){let score=this.hands[p].filter(c=>suit(c)===s).reduce((a,c)=>a+2+trumpRank[rank(c)],0);
     if(s+1>this.bid&&score>=15&&score>bestScore){best=s+1;bestScore=score;}}
    this.action(p,'B',best);
   }else{
    if(!this.declared[p])this.action(p,'D',0);
    if(this.eligible[p]&&!this.bella[p])this.action(p,'E',0);
    let lead=this.table.length?suit(this.table[0]):null,a=legal(this.hands[p],lead,this.trump);
    const cost=c=>suit(c)===this.trump?20+trumpRank[rank(c)]:normal[rank(c)];
    if(!this.table.length)a.sort((x,y)=>cost(y)-cost(x));
    else{
     let best=0;for(let i=1;i<this.table.length;i++)if(strength(this.table[i],lead,this.trump)>strength(this.table[best],lead,this.trump))best=i;
     let partner=((this.leader+best)%4)%2===p%2;
     let win=partner?[]:a.filter(c=>strength(c,lead,this.trump)>strength(this.table[best],lead,this.trump));
     a=(win.length?win:a).sort((x,y)=>cost(x)-cost(y));
    }
    this.action(p,'P',a[0]);
   }
  }
 }
 view(p){
  let hand=[...this.hands[p]],turn=this.turn;
  return {turn,ended:this.ended,redeal:this.redeal,bidding:this.bidding,bid:this.bid,bidder:this.bidder,trump:this.trump,
   leader:this.leader,tricks:this.tricks,callSeat:this.callSeat,callText:this.callText,callSeq:this.callSeq,callHistory:this.callHistory.map(h=>({...h})),
   lastLeader:this.lastLeader,lastTrick:[...this.lastTrick],winner:this.winner,level:this.level,
   meldHistory:this.meldHistory.map(h=>({...h})),meldResult:this.meldResult,history:this.history.map(h=>({...h,cards:[...h.cards]})),bidHistory:this.bidHistory.map(b=>({...b})),
   canKontra:this.canKontra(p),canBella:!this.ended&&this.eligible[p]&&!this.bella[p],
   canMeld:this.trump>=0&&!this.ended&&turn===p&&!this.declared[p]&&melds(hand).length>0,
   hand,legal:turn===p&&!this.ended&&this.trump>=0?legal(hand,this.table.length?suit(this.table[0]):null,this.trump):[],
   table:[...this.table],scores:this.score.map((n,i)=>(n+this.meldPoints[i]+this.bellaPoints[i])*(1<<this.level))};
 }
}
export function replay(seed,seats,events){
 let g=new Game(seed,seats.map(s=>s.startsWith('bot:')));g.seed=seed;g.automatic();
 for(let event of events){let [p,k,v]=event.split('|');g.action(Number(p),k,Number(v));g.automatic();}return g;
}
