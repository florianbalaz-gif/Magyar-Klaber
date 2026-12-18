package de.balaz.klaber;

import android.os.Handler;
import android.os.Looper;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.*;
import java.util.*;

/** Live inbox; no cached invite becomes actionable until sender and table are verified. */
final class KlaberInvites {
 interface Observer {void changed(List<Entry> active); void arrived(String name);}
 static final class Entry {
  final DocumentReference ref;
  final String from,to,table;
  final Timestamp stamp;
  final long created;
  final List<ListenerRegistration> listeners=new ArrayList<>();
  DocumentSnapshot profile,room;
  boolean removing;long retryAt;
  Entry(DocumentSnapshot s){
   ref=s.getReference();from=s.getString("from");to=s.getString("to");table=s.getString("table");
   stamp=s.getTimestamp("createdAt");created=stamp==null?0:stamp.toDate().getTime();
  }
  boolean matches(DocumentSnapshot s){
   return s.exists()&&Objects.equals(stamp,s.getTimestamp("createdAt"))&&Objects.equals(from,s.getString("from"))&&Objects.equals(to,s.getString("to"))&&Objects.equals(table,s.getString("table"));
  }
  String key(){return ref.getId()+":"+stamp;}
  String name(){String n=profile==null?null:profile.getString("name");return n==null?"Spieler":n;}
  InvitePolicy.State status(long now){return status(profile,room,now);}
  InvitePolicy.State status(DocumentSnapshot p,DocumentSnapshot r,long now){
   boolean checked=p!=null&&r!=null,open=false;
   long seen=0;
   if(p!=null){Timestamp at=p.getTimestamp("lastSeen");if(at!=null)seen=at.toDate().getTime();}
   if(r!=null){
    Object players=r.get("players");
    open=r.exists()&&Objects.equals(from,r.getString("owner"))&&"waiting".equals(r.getString("status"))
     &&players instanceof List&&((List<?>)players).size()<4&&!((List<?>)players).contains(to);
   }
   if(r!=null&&!open)return InvitePolicy.State.CLOSED;
   return InvitePolicy.state(created,now,checked,open,seen);
  }
  void stop(){for(ListenerRegistration l:listeners)l.remove();listeners.clear();}
 }
 final FirebaseFirestore db;final String uid;final Observer observer;
 final Handler handler=new Handler(Looper.getMainLooper());
 final Map<String,Entry> tracked=new HashMap<>();
 final Set<String> announced=new HashSet<>();
 ListenerRegistration listener;
 boolean running;
 final Runnable timer=new Runnable(){public void run(){if(running){refresh();handler.postDelayed(this,1000);}}};
 KlaberInvites(FirebaseFirestore d,String u,Observer o){db=d;uid=u;observer=o;}
 void start(){
  if(running)return;running=true;
  listener=db.collection("klaberInvites").whereEqualTo("to",uid).addSnapshotListener(MetadataChanges.INCLUDE,(s,e)->{
   if(!running||e!=null||s==null||s.getMetadata().isFromCache())return;
   Map<String,Entry> newest=new HashMap<>();
   for(DocumentSnapshot d:s.getDocuments()){
    if(d.getMetadata().hasPendingWrites())continue;
    Entry t=new Entry(d);if(t.from==null||t.to==null||t.table==null||t.stamp==null)continue;
    Entry old=newest.get(t.from);
    if(old==null||t.stamp.compareTo(old.stamp)>0){if(old!=null)remove(old);newest.put(t.from,t);}else remove(t);
   }
   Map<String,Entry> desired=new HashMap<>();for(Entry t:newest.values())desired.put(t.ref.getId(),t);
   for(Iterator<Map.Entry<String,Entry>> it=tracked.entrySet().iterator();it.hasNext();){
    Map.Entry<String,Entry> row=it.next();Entry n=desired.get(row.getKey());
    if(n==null||!n.key().equals(row.getValue().key())){row.getValue().stop();it.remove();}
   }
   for(Entry t:desired.values())if(!tracked.containsKey(t.ref.getId())){
    tracked.put(t.ref.getId(),t);
    if(System.currentTimeMillis()-t.created>=InvitePolicy.VALID_MS)continue;
    t.listeners.add(db.collection("klaberProfiles").document(t.from).addSnapshotListener(MetadataChanges.INCLUDE,(p,err)->{
     if(!running||err!=null||p==null||p.getMetadata().isFromCache())return;t.profile=p;refresh();
    }));
    t.listeners.add(db.collection("klaberTables").document(t.table).addSnapshotListener(MetadataChanges.INCLUDE,(r,err)->{
     if(!running||err!=null||r==null||r.getMetadata().isFromCache())return;t.room=r;refresh();
    }));
   }
   refresh();
  });
  handler.post(timer);
 }
 void refresh(){
  long now=System.currentTimeMillis();List<Entry> active=new ArrayList<>();
  for(Entry t:tracked.values()){
   InvitePolicy.State status=t.status(now);
   if(status==InvitePolicy.State.ACTIVE&&!t.removing){active.add(t);if(announced.add(t.key()))observer.arrived(t.name());}
   else if(status!=InvitePolicy.State.CHECKING&&status!=InvitePolicy.State.ACTIVE)remove(t);
  }
  active.sort((a,b)->Long.compare(b.created,a.created));observer.changed(active);
 }
 void remove(Entry t){
  if(t.removing||System.currentTimeMillis()<t.retryAt)return;t.removing=true;
  db.runTransaction(tx->{DocumentSnapshot s=tx.get(t.ref);if(t.matches(s))tx.delete(t.ref);return null;})
    .addOnFailureListener(e->{t.removing=false;t.retryAt=System.currentTimeMillis()+15000;});
 }
 void stop(){
  running=false;handler.removeCallbacks(timer);
  if(listener!=null){listener.remove();listener=null;}
  for(Entry e:tracked.values())e.stop();tracked.clear();
 }
}
