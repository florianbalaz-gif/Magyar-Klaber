import assert from 'node:assert/strict';
import {Game} from '../hosting/engine.mjs';
const game=new Game(123,[false,false,false,false]);
game.action(0,'B',1);game.action(1,'B',0);game.action(2,'B',2);game.action(3,'B',0);game.action(0,'B',0);game.action(1,'B',0);
const expected=['1 · Eichel','Passe','2 · Blatt','Passe','Passe','Passe'];
for(let p=0;p<4;p++){
 const v=game.view(p);assert.deepEqual(v.callHistory.map(c=>c.text),expected);assert.deepEqual(v.callHistory.map(c=>c.seq),[1,2,3,4,5,6]);assert.deepEqual(v.callHistory.map(c=>c.seat),[0,1,2,3,0,1]);
}
assert.equal(game.view(0).callSeq,6);assert.equal(game.view(0).callSeat,1);
console.log('All numbered and pass calls retained and synchronized across all four seats.');
