const assert=require('node:assert/strict');const vm=require('node:vm');const fs=require('node:fs');
// Minimal DOM with controlled time; tests the actual shared renderer without sound or network.
class Node{constructor(tag){this.tagName=tag;this.children=[];this.className='';this.textContent='';this.style={setProperty(){}};this.classList={add:n=>this.className+=' '+n,remove:n=>{this.className=this.className.split(' ').filter(x=>x!==n).join(' ')}};}
 append(...nodes){this.children.push(...nodes)} prepend(...nodes){this.children.unshift(...nodes)} replaceChildren(...nodes){this.children=nodes} setAttribute(){} querySelector(s){return walk(this,n=>n.className.split(' ').includes(s.slice(1)))[0]||null}}
function walk(node,pred){return [node,...node.children.flatMap(n=>walk(n,pred))].filter(pred)}
let now=0,timers=new Map(),seq=0;function step(ms){const end=now+ms;while(true){let due=[...timers].filter(([,t])=>t.at<=end).sort((a,b)=>a[1].at-b[1].at)[0];if(!due)break;now=due[1].at;timers.delete(due[0]);due[1].fn();}now=end;}
const window={};const context={window,document:{createElement:t=>new Node(t),addEventListener(){}},Date:{now:()=>now},setTimeout:(fn,ms)=>{timers.set(++seq,{fn,at:now+ms});return seq;},clearTimeout:id=>timers.delete(id),setInterval:()=>0,clearInterval(){},console};
vm.runInNewContext(fs.readFileSync('hosting/premium.js','utf8'),context);const premium=window.KlaberPremium;premium.setVolume(0,0);
const root=new Node('main');const base={bidding:true,ended:false,tricks:0,turn:0,bid:2,trump:-1,bidder:2,leader:0,table:[],hand:[0,1,3,7,9],legal:[],scores:[0,0],level:0,callSeq:0,callSeat:-1,callText:'',callHistory:[],meldHistory:[],history:[]};
function render(view,characters=[0,3,1,2],key='test'){premium.render(root,{view,my:0,key,names:['Du','Éva','Ilona','István'],characters},{send(){}})}
render(base);let variant=walk(root,n=>n.className.includes('kp-character'));assert.equal(variant.length,3);assert.ok(variant.every(n=>n.style.backgroundImage.includes('assets/characters/scene-')));
const all=[{seq:1,seat:0,text:'1 · Eichel'},{seq:2,seat:1,text:'Passe'},{seq:3,seat:2,text:'2 · Blatt'},{seq:4,seat:1,text:'Kontra'}];
let view={...base,callSeq:4,callSeat:1,callText:'Kontra',callHistory:all};render(view);
const own=()=>walk(root,n=>n.className==='kp-own-call').map(n=>n.textContent);const other=()=>walk(root,n=>n.className==='kp-call').map(n=>n.textContent);
assert.deepEqual(own(),['Du: 1 · Eichel']);step(2999);render(view);assert.deepEqual(own(),['Du: 1 · Eichel']);step(1);assert.deepEqual(other(),['Passe']);step(2999);assert.deepEqual(other(),['Passe']);step(1);assert.deepEqual(other(),['2 · Blatt']);step(3000);assert.deepEqual(other(),['Kontra']);step(3000);assert.deepEqual(other(),[]);
console.log('Shared UI: three-second muted announcements, in order, and independent character artwork.');
