const {initializeTestEnvironment,assertSucceeds,assertFails}=require('@firebase/rules-unit-testing');
const {doc,setDoc,updateDoc,getDoc,deleteDoc,serverTimestamp}=require('firebase/firestore');
const {readFileSync}=require('node:fs');
(async()=>{
 const env=await initializeTestEnvironment({projectId:'demo-klaber',firestore:{rules:readFileSync('firestore.rules','utf8')}});
 try{
 const a=env.authenticatedContext('alice').firestore(),b=env.authenticatedContext('bob').firestore(),c=env.authenticatedContext('carol').firestore(),anon=env.unauthenticatedContext().firestore();
 const ref=(db,id)=>doc(db,'klaberTables',id);
 const data=()=>({owner:'alice',players:['alice'],public:false,status:'waiting',createdAt:serverTimestamp(),seatOrder:['alice','','','']});
 await assertSucceeds(setDoc(ref(a,'new'),data()));
 await assertSucceeds(getDoc(ref(b,'new')));
 await assertFails(getDoc(ref(anon,'new')));
 await assertSucceeds(updateDoc(ref(b,'new'),{players:['alice','bob'],seatOrder:['alice','bob','','']}));
 await assertSucceeds(updateDoc(ref(c,'new'),{players:['alice','bob','carol'],seatOrder:['alice','bob','carol','']}));
 await assertFails(updateDoc(ref(c,'new'),{owner:'carol'}));
 await assertFails(updateDoc(ref(b,'new'),{players:['alice','bob','carol','mallory'],seatOrder:['alice','bob','carol','mallory']}));
 await env.withSecurityRulesDisabled(async ctx=>{
  await setDoc(ref(ctx.firestore(),'legacy'),{owner:'alice',players:['alice'],public:false,status:'waiting',createdAt:new Date()});
 });
 await assertSucceeds(updateDoc(ref(b,'legacy'),{players:['alice','bob']}));
 const guest=env.authenticatedContext('guest',{firebase:{sign_in_provider:'anonymous'}}).firestore();
 const guestDoc=doc(guest,'klaberTables','new','guests','guest');
 await assertSucceeds(updateDoc(ref(guest,'new'),{players:['alice','bob','carol','guest'],seatOrder:['alice','bob','carol','guest']}));
 await assertSucceeds(setDoc(guestDoc,{name:'Gast Max'}));
 await assertSucceeds(updateDoc(guestDoc,{name:'Max',character:3}));
 await assertFails(updateDoc(guestDoc,{character:4}));
 await assertFails(updateDoc(guestDoc,{character:'3'}));
 await assertFails(setDoc(doc(guest,'klaberTables','new','guests','alice'),{name:'Fake'}));
 await assertFails(setDoc(doc(guest,'klaberProfiles','guest'),{name:'Max',nameLower:'max',photo:'',lastSeen:serverTimestamp()}));
 await assertFails(getDoc(doc(anon,'klaberTables','new','guests','guest')));
 const reaction=doc(guest,'klaberTables','new','reactions','guest');
 await assertSucceeds(setDoc(reaction,{value:6,at:serverTimestamp()}));
 await assertFails(setDoc(reaction,{value:8,at:serverTimestamp()}));
 await assertFails(setDoc(doc(guest,'klaberTables','new','reactions','alice'),{value:0,at:serverTimestamp()}));
 await assertFails(setDoc(doc(a,'klaberTables','new','reactions','alice'),{value:9,at:serverTimestamp()}));
 await assertSucceeds(getDoc(doc(a,'klaberTables','new','reactions','guest')));
 // Stable invitation: re-invite replaces the same document; only the
 // sender or recipient may read/delete, only the sender may overwrite.
 await assertSucceeds(setDoc(doc(b,'klaberProfiles','bob'),{name:'Bob',nameLower:'bob',photo:'',character:1,lastSeen:serverTimestamp()}));
 await assertSucceeds(updateDoc(doc(b,'klaberProfiles','bob'),{character:3,lastSeen:serverTimestamp()}));
 await assertFails(updateDoc(doc(b,'klaberProfiles','bob'),{character:-1,lastSeen:serverTimestamp()}));
 await assertFails(updateDoc(doc(b,'klaberProfiles','bob'),{character:'1',lastSeen:serverTimestamp()}));
 await assertFails(updateDoc(doc(a,'klaberProfiles','bob'),{character:0,lastSeen:serverTimestamp()}));
 await assertSucceeds(setDoc(ref(a,'inviteTable'),data()));
 const inv=db=>doc(db,'klaberInvites','alice_bob');
 const payload=()=>({from:'alice',to:'bob',table:'inviteTable',createdAt:serverTimestamp()});
 await assertSucceeds(setDoc(inv(a),payload()));
 await assertSucceeds(setDoc(inv(a),payload()));
 await assertSucceeds(getDoc(inv(b)));
 await assertFails(getDoc(inv(c)));
 await assertFails(deleteDoc(inv(c)));
 await assertFails(setDoc(inv(b),payload()));
 await assertFails(setDoc(doc(a,'klaberInvites','self'),{...payload(),to:'alice'}));
 await assertSucceeds(deleteDoc(inv(b)));
 await assertSucceeds(setDoc(inv(a),payload()));
 await assertSucceeds(deleteDoc(inv(a)));
 await assertSucceeds(updateDoc(ref(a,'inviteTable'),{status:'playing'}));
 await assertFails(setDoc(inv(a),payload()));
 console.log('Firestore table join tests passed');
 }finally{await env.cleanup();}
})().catch(e=>{console.error(e);process.exitCode=1;});
