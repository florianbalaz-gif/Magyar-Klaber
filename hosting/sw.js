const CACHE='klaber-web-19';
const FILES=['/','/invite.html','/rules.html','/geschichte.html','/index.html','/style.css','/app.mjs','/engine.mjs','/manifest.webmanifest',
 ...Array.from({length:4},(_,i)=>'/assets/deck/suit-'+i+'.webp'),'/assets/deck/suit-symbols.webp','/invite-policy.mjs','/premium.js','/premium.css','/premium.html','/assets/cafe.webp','/assets/music/cafe.ogg','/assets/music/play.ogg','/assets/music/final.ogg','/assets/music/meld.ogg','/assets/music/win.ogg','/assets/music/kontra.ogg','/assets/violin_csardas.mp3','/assets/trick_snap.wav',
 ...[0,2,3].map(i=>'/assets/characters/scene-'+i+'.webp'), ...[0,1,2,3].map(i=>'/assets/characters/smile-'+i+'.webp'),
 ...['felt_table','player_0','player_1','player_2','player_3','court_0','court_1','court_2','court_3'].map(n=>'/assets/'+n+'.webp')];
self.addEventListener('install',e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(FILES)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
 let u=new URL(e.request.url);
 if(u.origin!==self.location.origin||u.pathname.startsWith('/__')||e.request.method!=='GET')return;
 if(e.request.mode==='navigate'){e.respondWith(fetch(e.request,{cache:'no-store'}).catch(()=>caches.match('/index.html')));return;}
 if(FILES.includes(u.pathname))e.respondWith(fetch(e.request,{cache:'no-store'}).then(r=>{if(r.ok&&r.status===200)caches.open(CACHE).then(c=>c.put(e.request,r.clone()));return r;}).catch(()=>caches.match(e.request,{ignoreSearch:true})));
});
