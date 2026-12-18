import assert from "node:assert/strict";
import {readFileSync} from 'node:fs';
import {isDeepStrictEqual} from 'node:util';
import {Game} from '../hosting/engine.mjs';
let count=0;
for(let line of readFileSync(process.argv[2],'utf8').trim().split('\n')){
 let {seed,steps}=JSON.parse(line),g=new Game(seed,[false,true,true,true]);g.automatic();
 for(let {view,action} of steps){
  let actual=g.view(0);
  for(let key of Object.keys(view))if(!isDeepStrictEqual(actual[key],view[key]))
   throw Error('Seed '+seed+' step '+count+' '+key+' JS='+JSON.stringify(actual[key])+' Java='+JSON.stringify(view[key]));
  if(action){g.action(0,...action);g.automatic();}count++;
 }
}
console.log('Crossplay: '+count+' matching snapshots');

// Independent rule regression: equal nontrump height cancels, trump breaks only exact height/length ties.
const {meldResult}=await import('../hosting/engine.mjs');
const m=(length,high,s,points)=>({length,high,s,points});
assert.deepEqual(meldResult([[m(3,5,0,20)],[m(3,5,1,20)]],3),{winner:-1,reason:'tie',points:[0,0]});
assert.deepEqual(meldResult([[m(3,5,0,20)],[m(3,5,3,20)]],3),{winner:1,reason:'trump',points:[0,20]});
assert.deepEqual(meldResult([[m(4,4,0,50),m(3,6,1,20)],[m(3,7,3,20)]],3),{winner:0,reason:'length',points:[70,0]});
assert.deepEqual(meldResult([[m(3,5,3,20)],[m(3,6,1,20)]],3),{winner:1,reason:'height',points:[0,20]});
console.log('Meld tie, trump, height, length and team scoring tests passed');
