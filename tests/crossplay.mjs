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
