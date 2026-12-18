package de.balaz.klaber;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.*;
import java.util.*;
import de.balaz.klaber.KlaberRules.*;

public class KlaberOnlineActivity extends Activity {
 KlaberPremiumView premium;
 final Map<String,ListenerRegistration> premiumProfileRequests=new HashMap<>();
 void closePremium(){if(premium!=null){premium.dispose();premium=null;}for(ListenerRegistration r:premiumProfileRequests.values())r.remove();premiumProfileRequests.clear();}
 void renderPremium(){
  List<String> players=(List<String>)view.get("seats");if(players==null||players.size()!=4)return;
  int my=players.indexOf(uid);if(my<0)return;
  if(premium==null){music.stop();premium=new KlaberPremiumView(this,new KlaberPremiumView.Actions(){
   public void send(String k,int v){KlaberOnlineActivity.this.send(k,v);}
   public void restart(){if(host&&Boolean.TRUE.equals(view.get("ended")))resetGame(roomId);}
   public void leave(){if(host)KlaberOnlineActivity.this.leave();else home();}
   public void react(int i){if(roomId==null)return;long now=System.currentTimeMillis();if(now-lastReactionAt<2200)return;lastReactionAt=now;Map<String,Object> d=new HashMap<>();d.put("value",i);d.put("at",FieldValue.serverTimestamp());table(roomId).collection("reactions").document(uid).set(d).addOnFailureListener(KlaberOnlineActivity.this::error);}
   public void speak(String words){audio.say(words);}
   public void stopSpeech(){audio.stopSpeech();}
  });setContentView(premium);}
  List<String> names=new ArrayList<>(),reactions=new ArrayList<>(),photos=new ArrayList<>();List<Integer> characters=new ArrayList<>();
  for(int p=0;p<4;p++){String id=players.get(p);int rel=(p-my+4)%4;
   names.add(id.startsWith("bot:")?new String[]{"Du","KI 1","Partner","KI 2"}[rel]:display(players,p));
   Map<String,Object> prof=profiles.get(id);photos.add(id.equals(uid)&&!isGuest()?myPhoto:prof==null?null:(String)prof.get("photo"));
   characters.add(id.startsWith("bot:")?KlaberCharacters.bot(p):id.equals(uid)?myCharacter:KlaberCharacters.value(prof==null?null:prof.get("character"),prof==null?null:prof.get("photo")));
   Integer r=reactionValues.get(id);Long at=reactionTimes.get(id);reactions.add(r!=null&&at!=null&&r>=0&&r<reactionIcons.length&&at+3500>System.currentTimeMillis()?reactionIcons[r]:null);
   if(!id.startsWith("bot:")&&!id.equals(uid)&&!premiumProfileRequests.containsKey(id)){
    final String watchedRoom=roomId;ListenerRegistration listener=db.collection("klaberProfiles").document(id).addSnapshotListener((s,e)->{if(e==null&&s!=null&&s.exists()&&premium!=null&&Objects.equals(roomId,watchedRoom)){profiles.put(id,s.getData());renderPremium();}});premiumProfileRequests.put(id,listener);
   }
  }
  Map<String,Object> opts=new HashMap<>();opts.put("view",view);opts.put("key",roomId);opts.put("my",my);opts.put("names",names);opts.put("reactions",reactions);opts.put("photos",photos);opts.put("characters",characters);opts.put("restart",host);
  premium.update(opts);
 }
 KlaberMusic music; GameAudio audio; int lastCallSeq=-1,lastTricks=-1,lastPlayed=-1;boolean dealShown,celebrated;
 String guestName=null;int myCharacter=0;
 boolean isGuest(){return auth!=null&&auth.user()!=null&&auth.user().isAnonymous();}
 void guestDialog(){
  EditText field=new EditText(this);field.setSingleLine(true);field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});field.setHint("Gastname");
  if(guestName!=null)field.setText(guestName);
  new AlertDialog.Builder(this).setTitle("Als Gast spielen").setView(field)
   .setNegativeButton("Abbrechen",null).setPositiveButton("Weiter",(d,w)->{
    String n=field.getText().toString().trim();if(n.length()<2){msg("Mindestens 2 Zeichen.");guestDialog();return;}
    guestName=n;KlaberCharacters.choose(this,myCharacter,i->{myCharacter=i;if(isGuest())ready();else auth.guest(this::ready);});
   }).show();
 }
 void publishGuest(String id,Runnable done){
  if(!isGuest()){done.run();return;}
  Map<String,Object> guest=new HashMap<>();guest.put("name",guestName);guest.put("character",myCharacter);
  table(id).collection("guests").document(uid).set(guest)
   .addOnSuccessListener(v->done.run()).addOnFailureListener(this::error);
 }
 final Map<String,ListenerRegistration> guestListeners=new HashMap<>();
 final String[] reactionIcons={"😂","👍","😮","😎","👏","❤️","🍻","🖕","💩"};
 final Map<String,Integer> reactionValues=new HashMap<>();
 final Map<String,Long> reactionTimes=new HashMap<>();
 ListenerRegistration reactionListener;long lastReactionAt;
 void chooseReaction(){
  if(roomId==null)return;
  new AlertDialog.Builder(this).setTitle("Reaktion")
   .setItems(reactionIcons,(d,i)->{
    long now=System.currentTimeMillis();if(now-lastReactionAt<2200)return;lastReactionAt=now;
    Map<String,Object> data=new HashMap<>();data.put("value",i);data.put("at",FieldValue.serverTimestamp());
    table(roomId).collection("reactions").document(uid).set(data).addOnFailureListener(this::error);
   }).setNegativeButton("Schließen",null).show();
 }
 void applyReactions(KlaberTableView table,List<String> seats,int my){
  long now=System.currentTimeMillis();
  for(int i=0;i<4;i++){String player=seats.get((i+my)%4);Integer v=reactionValues.get(player);Long at=reactionTimes.get(player);
   if(v!=null&&at!=null&&v>=0&&v<reactionIcons.length&&at+3500>now)table.setReaction(i,reactionIcons[v],at+3500-now);
  }
 }
 void showHistory(){
  if(view==null||!(view.get("history") instanceof List))return;
  StringBuilder out=new StringBuilder();List<String> seats=(List<String>)view.get("seats");
  int index=0;for(Object item:(List<?>)view.get("history"))if(item instanceof Map){
   Map<?,?> h=(Map<?,?>)item;int winner=((Number)h.get("winner")).intValue();
   out.append("Stich ").append(++index).append(" · ").append(display(seats,winner)).append(" · ").append(h.get("points")).append(" Punkte\n");
   List<?> cards=(List<?>)h.get("cards");int leader=((Number)h.get("leader")).intValue();
   for(int j=0;j<cards.size();j++){int id=((Number)cards.get(j)).intValue();
    out.append(display(seats,(leader+j)%4)).append(": ").append(Rank.values()[id%8]).append(" ").append(Suit.values()[id/8]).append("\n");}
   out.append("\n");
  }
  new AlertDialog.Builder(this).setTitle("Stichübersicht").setMessage(out.toString()).setPositiveButton("Schließen",null).show();
 }
 String lastCallText="";int lastCallSeat=-1;long callTime;
 FirebaseFirestore db; KlaberAuth auth; String uid,roomId,page="",pendingInvite;
 LinearLayout column; ListenerRegistration roomListener,viewListener;
 final Map<String,ListenerRegistration> commandListeners=new HashMap<>();
 DocumentSnapshot room; Map<String,Object> view; boolean host,processing,sendBusy;
 final Map<String,Map<String,Object>> profiles=new HashMap<>();
 final int cream=0xfff4dfae,green=0xff103c32;
 @Override public void onCreate(Bundle b){super.onCreate(b);KlaberCardArt.init(this);music=new KlaberMusic(this);audio=new GameAudio(this);
  auth=new KlaberAuth(this);
  Uri uri=getIntent().getData();
  if(uri!=null)pendingInvite=uri.getQueryParameter("table");
  if(b!=null){roomId=b.getString("room");pendingInvite=b.getString("invite");guestName=b.getString("guestName");myCharacter=b.getInt("character",0);}
  if(auth.user()==null){init();title("Google-Anmeldung");btn("Mit Google anmelden",()->auth.login(this::ready));btn("Als Gast spielen",this::guestDialog);return;}
  ready();
 }
 void ready(){
  uid=auth.user().getUid();db=FirebaseFirestore.getInstance();
  if(isGuest()){if(guestName==null){guestDialog();return;}if(roomId!=null){watch(roomId);return;}if(pendingInvite!=null){String id=pendingInvite;pendingInvite=null;join(id);return;}home();return;}
  db.collection("klaberProfiles").document(uid).get().addOnSuccessListener(s->{
   if(!s.exists()||s.getString("name")==null||s.getString("name").length()<2||s.getString("name").length()>24){profile();return;}
   startPresence(s);listenInvites();
   if(roomId!=null){watch(roomId);return;}
   if(pendingInvite!=null){String id=pendingInvite;pendingInvite=null;join(id);return;}
   if(getIntent().getBooleanExtra("profile",false)){profile();return;}
   if(getIntent().getBooleanExtra("onlinePlayers",false))onlinePlayers();else home();
  }).addOnFailureListener(e->failure("Spielerprofil laden",e));
 }
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("room",roomId);b.putString("invite",pendingInvite);if(isGuest()){b.putString("guestName",guestName);b.putInt("character",myCharacter);}}
 void startPresence(DocumentSnapshot profile){
  // Replace legacy profile fields with the schema required by the current rules.
  String name=profile.getString("name"),lower=profile.getString("nameLower"),photo=profile.getString("photo");
  myName=name;myPhoto=photo;myCharacter=KlaberCharacters.value(profile.get("character"),photo);KlaberCharacters.saveLocal(this,myCharacter);
  if(name==null||name.length()<2||name.length()>24)return;
  Map<String,Object> data=new HashMap<>();
  data.put("name",name);data.put("nameLower",name.toLowerCase(Locale.ROOT));
  data.put("photo",photo==null?"":photo);data.put("character",myCharacter);data.put("lastSeen",FieldValue.serverTimestamp());
  db.collection("klaberProfiles").document(uid).set(data)
   .addOnSuccessListener(v->{if(!isFinishing()){presenceReady=true;pulse();}})
   .addOnFailureListener(e->failure("Online-Status des Profils speichern",e));
 }
 void failure(String operation,Exception e){
  String detail=e instanceof FirebaseFirestoreException?((FirebaseFirestoreException)e).getCode().name():e.getMessage();
  android.util.Log.e("KlaberOnline",operation,e);
  if(!isFinishing())msg(operation+" · "+(detail==null?"Verbindung fehlgeschlagen":detail));
 }
 boolean presenceReady=false;
 TextView onlineCount,inviteStatus;
 KlaberInvites inbox;
 List<KlaberInvites.Entry> currentInvites=new ArrayList<>();
 String inviteRows="";
 final Map<String,TextView> countdowns=new HashMap<>();
 LinearLayout inviteList;
 void listenInvites(){
  if(db==null||uid==null||isGuest())return;
  if(inbox==null)inbox=new KlaberInvites(db,uid,new KlaberInvites.Observer(){
   public void changed(List<KlaberInvites.Entry> active){
    currentInvites=active;
    if(inviteStatus!=null&&page.equals("home"))inviteStatus.setText("Einladungen"+(active.isEmpty()?"":" · "+active.size()));
    if(page.equals("invites"))paintInvites();
   }
   public void arrived(String name){
    if(isFinishing())return;
    msg(name+" lädt dich ein.");
    int volume=Math.round(GameAudio.volume(KlaberOnlineActivity.this,"sfx")*100);
    if(volume>0)try{
     android.media.ToneGenerator tone=new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,volume);
     tone.startTone(android.media.ToneGenerator.TONE_PROP_ACK,200);presence.postDelayed(tone::release,300);
    }catch(RuntimeException ignored){}
   }
  });
  inbox.start();
 }
 void paintInvites(){
  if(inviteList==null)return;
  StringBuilder key=new StringBuilder();for(KlaberInvites.Entry t:currentInvites)key.append(t.key()).append('|');
  if(!key.toString().equals(inviteRows)){
   inviteRows=key.toString();inviteList.removeAllViews();countdowns.clear();LinearLayout saved=column;column=inviteList;
   if(currentInvites.isEmpty())line("Keine aktuellen Einladungen.");
   for(KlaberInvites.Entry t:currentInvites){
    line(t.name()+" lädt dich ein · ● Online");
    TextView clock=new TextView(this);clock.setTextColor(cream);clock.setGravity(17);column.addView(clock);countdowns.put(t.key(),clock);
    btn("Beitreten",()->join(t.table,t));btn("Ablehnen",()->{inbox.remove(t);inbox.refresh();});
   }
   column=saved;
  }
  for(KlaberInvites.Entry t:currentInvites){TextView clock=countdowns.get(t.key());if(clock!=null)clock.setText("Noch "+InvitePolicy.countdown(t.created,System.currentTimeMillis()));}
 }
 Query onlineQuery(){
  return db.collection("klaberProfiles").whereGreaterThanOrEqualTo("lastSeen",
   new com.google.firebase.Timestamp(new java.util.Date(System.currentTimeMillis()-InvitePolicy.OFFLINE_MS)));
 }
 void refreshOnlineCount(){
  TextView label=onlineCount;if(label==null||db==null)return;
  onlineQuery().count().get(AggregateSource.SERVER).addOnSuccessListener(s->{
   if(label==onlineCount&&page.equals("home"))label.setText("● "+s.getCount()+" online");
  }).addOnFailureListener(e->{if(label==onlineCount)label.setText("Online · –");});
 }
 final android.os.Handler presence=new android.os.Handler(android.os.Looper.getMainLooper());
 final Runnable heartbeat=new Runnable(){public void run(){if(db!=null&&uid!=null&&!isFinishing()){
  db.collection("klaberProfiles").document(uid).update("lastSeen",FieldValue.serverTimestamp());
  if(page.equals("home"))refreshOnlineCount();
  presence.postDelayed(this,InvitePolicy.HEARTBEAT_MS);
 }}};
 void pulse(){if(!presenceReady)return;presence.removeCallbacks(heartbeat);presence.post(heartbeat);}
 void init(){
  closePremium();fixedGame=false;
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(green);
  column=new LinearLayout(this);column.setOrientation(1);column.setPadding(24,28,24,28);scroll.addView(column);setContentView(scroll);
 }
 LinearLayout gameActions;
 boolean fixedGame;
 void gameInit(){
  fixedGame=true;column=new KlaberGameLayout(this);setContentView(column);
 }
 void gameLine(String text){KlaberGameLayout.label(column,text);}
 void gameButton(String text,Runnable action){KlaberGameLayout.button(column,text,action);}
 void title(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(23);t.setTextColor(cream);t.setGravity(17);t.setPadding(0,12,0,12);column.addView(t);}
 void line(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(cream);t.setTextSize(16);t.setGravity(17);t.setPadding(4,8,4,8);column.addView(t);}
 void btn(String s,Runnable r){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(cream);
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff275b48,green});g.setCornerRadius(20);g.setStroke(2,0xffb89961);b.setBackground(g);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(0,6,0,6);column.addView(b,lp);b.setOnClickListener(v->r.run());}
 EditText input(String hint){EditText e=new EditText(this);e.setSingleLine();e.setTextColor(cream);e.setHintTextColor(0xffb5c8bf);e.setHint(hint);column.addView(e);return e;}
 void error(Exception e){if(!isFinishing())Toast.makeText(this,e.getMessage()==null?"Verbindung fehlgeschlagen":e.getMessage(),Toast.LENGTH_LONG).show();}
 void msg(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 DocumentReference table(String id){return db.collection("klaberTables").document(id);}
 void home(){music.stage(0);detach();if(GameAudio.volume(this,"music")>0)music.start();roomId=null;page="home";init();title("MAGYAR KLÁBER · ONLINE");
  if(isGuest()){line(guestName+" · GAST");btn("Gastname ändern",this::guestDialog);btn("Tischcharakter auswählen",()->KlaberCharacters.choose(this,myCharacter,i->{myCharacter=i;home();}));btn("Zufälligen Tisch finden",this::randomTable);btn("Privaten Tisch erstellen",()->create(false));EditText code=input("Einladungscode");btn("Einladung beitreten",()->join(code.getText().toString().trim()));btn("Gastsitzung beenden",()->auth.endGuest(()->{guestName=null;myCharacter=0;finish();}));return;}
  onlineCount=new TextView(this);onlineCount.setTextColor(cream);onlineCount.setTextSize(20);
  onlineCount.setGravity(17);onlineCount.setText("Online · …");column.addView(onlineCount);
  onlineCount.setOnClickListener(v->onlinePlayers());refreshOnlineCount();
  btn("Online-Spieler einladen",this::onlinePlayers);
  btn("Mein Profil",this::profile);btn("Freunde suchen und verwalten",this::friends);
  inviteStatus=new TextView(this);inviteStatus.setTextColor(cream);inviteStatus.setTextSize(17);
  inviteStatus.setGravity(17);inviteStatus.setPadding(8,16,8,16);inviteStatus.setText("Einladungen"+(currentInvites.isEmpty()?"":" · "+currentInvites.size()));
  column.addView(inviteStatus);inviteStatus.setOnClickListener(v->invites());listenInvites();
  btn("Zufälligen Tisch finden",this::randomTable);btn("Privaten Tisch erstellen",()->create(false));
  EditText code=input("Einladungscode");btn("Einladung beitreten",()->join(code.getText().toString().trim()));
  String saved=getSharedPreferences("online",0).getString(uid,null);
  if(saved!=null)btn("Gespeicherten Tisch öffnen",()->watch(saved));
  btn("Schließen",this::finish);
 }
 void onlinePlayers(){
  page="online";init();title("Spieler online");
  line("Zu einem neuen privaten Tisch einladen");
  onlineQuery().get(Source.SERVER).addOnSuccessListener(s->{
   if(!page.equals("online"))return;int n=0;
   for(DocumentSnapshot p:s.getDocuments()){
    if(p.getId().equals(uid))continue;n++;
    String name=p.getString("name");line("● "+(name==null?"Spieler":name));
    btn("An den Tisch einladen",()->create(false,p.getId()));
   }
   if(n==0)line("Zurzeit sind keine weiteren Spieler online.");
  }).addOnFailureListener(this::error);
  btn("Zurück",this::home);
 }
 void inviteToCurrentTable(){
  String id=roomId;if(id==null)return;
  onlineQuery().get(Source.SERVER).addOnSuccessListener(s->{
   if(!page.equals("table")||!id.equals(roomId))return;
   List<String> ids=new ArrayList<>(),labels=new ArrayList<>();
   List<String> seated=room==null?Collections.emptyList():seats(room);
   for(DocumentSnapshot p:s.getDocuments())if(!p.getId().equals(uid)&&!seated.contains(p.getId())){
    ids.add(p.getId());labels.add(p.getString("name")==null?"Spieler":p.getString("name"));
   }
   if(ids.isEmpty()){msg("Keine weiteren Spieler online.");return;}
   new AlertDialog.Builder(this).setTitle("Spieler an diesen Tisch einladen")
    .setItems(labels.toArray(new String[0]),(dialog,index)->share(id,ids.get(index)))
    .setNegativeButton("Schließen",null).show();
  }).addOnFailureListener(this::error);
 }
 String myPhoto="";
 String myName="";
 ImageView profileImage;
 void profile(){
  page="profile";init();title("Mein Spielerprofil");profileImage=new ImageView(this);profileImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
  LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(160,160);ip.gravity=17;column.addView(profileImage,ip);
  EditText name=input("Spielername");myName="Spieler";myPhoto="avatar:0";
  line("Tischcharakter (unabhängig vom Profilfoto)");ImageView characterPreview=new ImageView(this);photo(characterPreview,"avatar:"+myCharacter);column.addView(characterPreview,dp(100),dp(100));btn("Tischcharakter auswählen",()->KlaberCharacters.choose(this,myCharacter,i->{myCharacter=i;photo(characterPreview,"avatar:"+i);}));
  line("Profilfoto");
  db.collection("klaberProfiles").document(uid).get().addOnSuccessListener(s->{if(!page.equals("profile"))return;
   if(s.exists()){myName=s.getString("name");myPhoto=s.getString("photo");myCharacter=KlaberCharacters.value(s.get("character"),myPhoto);photo(characterPreview,"avatar:"+myCharacter);}name.setText(myName);photo(profileImage,myPhoto);
  }).addOnFailureListener(this::error);
  LinearLayout choices=new LinearLayout(this);choices.setGravity(17);column.addView(choices);
  for(int i=0;i<4;i++){final int index=i;ImageView choice=new ImageView(this);photo(choice,"avatar:"+i);choices.addView(choice,dp(68),dp(68));
   choice.setContentDescription("Spielfigur "+(i+1));choice.setOnClickListener(v->{myPhoto="avatar:"+index;photo(profileImage,myPhoto);});}
  btn("Foto aus Galerie",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),11));
  btn("Kamera",()->{try{startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE),12);}catch(Exception e){error(e);}});
  btn("Foto entfernen",()->{myPhoto="";photo(profileImage,"");});
  btn("Profil speichern",()->{
   String n=name.getText().toString().trim();if(n.length()<2||n.length()>24){msg("Name muss 2 bis 24 Zeichen haben.");return;}
   Map<String,Object> data=new HashMap<>();data.put("name",n);data.put("nameLower",n.toLowerCase(Locale.ROOT));data.put("photo",myPhoto==null?"":myPhoto);data.put("character",myCharacter);data.put("lastSeen",FieldValue.serverTimestamp());
   db.collection("klaberProfiles").document(uid).set(data).addOnSuccessListener(v->{KlaberCharacters.saveLocal(this,myCharacter);profiles.remove(uid);msg("Profil gespeichert");presenceReady=true;pulse();listenInvites();if(pendingInvite!=null){String id=pendingInvite;pendingInvite=null;join(id);}else if(roomId!=null)watch(roomId);else home();}).addOnFailureListener(e->failure("Profil speichern",e));
  });
  btn("Zurück",this::home);
 }
 Bitmap decode(String b64){try{if(b64!=null&&b64.startsWith("avatar:"))return KlaberTableView.avatar(this,Integer.parseInt(b64.substring(7)));if(b64==null||b64.isEmpty())return null;byte[] b=android.util.Base64.decode(b64,0);return BitmapFactory.decodeByteArray(b,0,b.length);}catch(Exception e){return null;}}
 void photo(ImageView v,String b64){Bitmap b=decode(b64);if(b!=null)v.setImageBitmap(b);else v.setImageResource(R.drawable.klaber_icon);
  GradientDrawable bg=new GradientDrawable();bg.setShape(GradientDrawable.OVAL);bg.setColor(green);bg.setStroke(3,0xffb89961);v.setBackground(bg);v.setClipToOutline(true);
 }
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
  if(result!=RESULT_OK||data==null||!page.equals("profile"))return;
  try{
   Bitmap b;
   if(request==11&&data.getData()!=null){
    BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
    try(java.io.InputStream in=getContentResolver().openInputStream(data.getData())){BitmapFactory.decodeStream(in,null,o);}
    o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1024)o.inSampleSize*=2;o.inJustDecodeBounds=false;
    try(java.io.InputStream in=getContentResolver().openInputStream(data.getData())){b=BitmapFactory.decodeStream(in,null,o);}
   }else if(request==12&&data.getExtras()!=null)b=(Bitmap)data.getExtras().get("data");else return;
   if(b==null)return;int size=Math.min(b.getWidth(),b.getHeight());Bitmap crop=Bitmap.createBitmap(b,(b.getWidth()-size)/2,(b.getHeight()-size)/2,size,size);
   Bitmap small=Bitmap.createScaledBitmap(crop,256,256,true);java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();small.compress(Bitmap.CompressFormat.JPEG,80,out);
   myPhoto=android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);photo(profileImage,myPhoto);
  }catch(Exception e){error(e);}
 }
 void friends(){
  page="friends";init();title("Freunde");EditText search=input("Spielername suchen");
  btn("Suchen",()->{
   String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);if(q.length()<2){msg("Mindestens 2 Zeichen eingeben.");return;}
   db.collection("klaberProfiles").orderBy("nameLower").startAt(q).endAt(q+"\uf8ff").limit(20).get().addOnSuccessListener(s->{
    if(!page.equals("friends"))return;for(DocumentSnapshot d:s.getDocuments()){if(d.getId().equals(uid))continue;
     LinearLayout row=new LinearLayout(this);row.setGravity(17);column.addView(row);
     ImageView img=new ImageView(this);photo(img,d.getString("photo"));row.addView(img,80,80);
     TextView label=new TextView(this);label.setTextColor(cream);label.setText("  "+d.getString("name"));row.addView(label);
     btn("Freundschaft anfragen",()->friendRequest(d.getId()));}
    if(s.isEmpty())line("Keine Treffer");
   }).addOnFailureListener(this::error);
  });
  btn("Anfragen und Freunde anzeigen",this::friendList);btn("Zurück",this::home);
 }
 void friendRequest(String other){
  String key=uid.compareTo(other)<0?uid+"_"+other:other+"_"+uid;
  DocumentReference ref=db.collection("klaberFriendships").document(key);
  Map<String,Object> m=new HashMap<>();m.put("from",uid);m.put("to",other);m.put("members",Arrays.asList(uid,other));m.put("status","pending");
  ref.get().addOnSuccessListener(s->{if(s.exists()){msg("Anfrage oder Freundschaft besteht bereits.");return;}ref.set(m).addOnSuccessListener(v->msg("Anfrage gesendet")).addOnFailureListener(this::error);}).addOnFailureListener(this::error);
 }
 void friendList(){page="friendlist";init();title("Freundesliste");
  db.collection("klaberFriendships").whereArrayContains("members",uid).get().addOnSuccessListener(s->{
   if(!page.equals("friendlist"))return;
   for(DocumentSnapshot d:s.getDocuments()){
    String from=d.getString("from"),to=d.getString("to"),other=uid.equals(from)?to:from,status=d.getString("status");
    if("declined".equals(status))continue;
    LinearLayout row=new LinearLayout(this);row.setGravity(17);column.addView(row);
    ImageView img=new ImageView(this);row.addView(img,80,80);TextView text=new TextView(this);text.setTextColor(cream);text.setText("  Spieler");row.addView(text);
    db.collection("klaberProfiles").document(other).get().addOnSuccessListener(p->{com.google.firebase.Timestamp seen=p.getTimestamp("lastSeen");
     boolean online=seen!=null&&System.currentTimeMillis()-seen.toDate().getTime()<InvitePolicy.OFFLINE_MS;
     text.setText("  "+p.getString("name")+(online?" · Online":" · Offline"));photo(img,p.getString("photo"));});
    if("pending".equals(status)&&uid.equals(to)){
     btn("Annehmen",()->d.getReference().update("status","accepted").addOnSuccessListener(v->friendList()).addOnFailureListener(this::error));
     btn("Ablehnen",()->d.getReference().update("status","declined").addOnSuccessListener(v->friendList()).addOnFailureListener(this::error));
    }
    else if("pending".equals(status))line("Anfrage ausstehend");
    else if("accepted".equals(status))btn("Zum privaten Tisch einladen",()->create(false,other));
   }
   if(s.isEmpty())line("Noch keine Freunde.");
  }).addOnFailureListener(this::error);
  btn("Zurück",this::friends);
 }
 void create(boolean pub){create(pub,null);}
 void create(boolean pub,String invite){
  DocumentReference ref=db.collection("klaberTables").document();
  Map<String,Object> m=new HashMap<>();m.put("owner",uid);m.put("players",Collections.singletonList(uid));m.put("public",pub);m.put("status","waiting");m.put("createdAt",FieldValue.serverTimestamp());m.put("seatOrder",Arrays.asList(uid,"","",""));
  ref.set(m).addOnSuccessListener(v->publishGuest(ref.getId(),()->{watch(ref.getId());if(invite!=null)share(ref.getId(),invite);})).addOnFailureListener(this::error);
 }
 void randomTable(){
  db.collection("klaberTables").whereEqualTo("public",true).limit(30).get(Source.SERVER).addOnSuccessListener(s->{
   List<String> options=new ArrayList<>();for(DocumentSnapshot d:s.getDocuments()){
    List<String> seats=d.get("players") instanceof List?(List<String>)d.get("players"):Collections.emptyList();
    if(seats.contains(uid)){watch(d.getId());return;}
    if("waiting".equals(d.getString("status"))&&seats.size()<4)options.add(d.getId());
   }if(options.isEmpty())create(true);else join(options.get(new Random().nextInt(options.size())));
  }).addOnFailureListener(this::error);
 }
 void join(String id){join(id,null);}
 void join(String id,KlaberInvites.Entry invitation){
  if(id==null||!id.matches("[A-Za-z0-9]{20}")){msg("Ungültiger Einladungscode.");return;}
  DocumentReference ref=table(id);
  db.runTransaction(tx->{DocumentSnapshot s=tx.get(ref);if(!s.exists())throw new IllegalStateException("Tisch nicht gefunden");
   List<String> seats=new ArrayList<>((List<String>)s.get("players"));
   if(invitation!=null){
    DocumentSnapshot inv=tx.get(invitation.ref),sender=tx.get(db.collection("klaberProfiles").document(invitation.from));
    if(!invitation.matches(inv)||invitation.status(sender,s,System.currentTimeMillis())!=InvitePolicy.State.ACTIVE)
     throw new IllegalStateException("Einladung nicht mehr gültig");
    tx.delete(invitation.ref);
   }
   if(seats.contains(uid))return null;
   if(!"waiting".equals(s.getString("status"))||seats.size()>=4)throw new IllegalStateException("Tisch voll oder gestartet");
   seats.add(uid);
   if(s.get("seatOrder") instanceof List){List<String> order=new ArrayList<>((List<String>)s.get("seatOrder"));int free=order.indexOf("");if(free<0)throw new IllegalStateException("Kein freier Platz");order.set(free,uid);tx.update(ref,"players",seats,"seatOrder",order);}
   else tx.update(ref,"players",seats);return null;
  }).addOnSuccessListener(v->publishGuest(id,()->watch(id))).addOnFailureListener(this::error);
 }
 void invites(){
  page="invites";init();title("Einladungen");
  inviteList=new LinearLayout(this);inviteList.setOrientation(1);column.addView(inviteList);
  inviteRows="!";paintInvites();listenInvites();btn("Zurück",this::home);
 }
 void share(String id,String recipient){
  if(recipient!=null){
   Map<String,Object> m=new HashMap<>();m.put("from",uid);m.put("to",recipient);m.put("table",id);m.put("createdAt",FieldValue.serverTimestamp());
   db.collection("klaberInvites").document(uid+"_"+recipient).set(m).addOnSuccessListener(v->msg("Einladung an Freund gesendet")).addOnFailureListener(this::error);return;
  }
  String project=FirebaseApp.getInstance().getOptions().getProjectId();
  String link="https://"+project+".firebaseapp.com/invite?table="+id;
  Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"Komm an meinen Magyar Kláber Tisch! "+link);
  try{send.setPackage("com.whatsapp");startActivity(send);}catch(ActivityNotFoundException e){send.setPackage(null);startActivity(Intent.createChooser(send,"Einladung teilen"));}
 }
 void detach(){
  closePremium();  if(roomListener!=null){roomListener.remove();roomListener=null;}
  if(viewListener!=null){viewListener.remove();viewListener=null;}
  for(ListenerRegistration listener:commandListeners.values())listener.remove();
  if(reactionListener!=null){reactionListener.remove();reactionListener=null;}reactionValues.clear();reactionTimes.clear();
  commandListeners.clear();for(ListenerRegistration l:guestListeners.values())l.remove();guestListeners.clear();
 }
 @Override protected void onResume(){super.onResume();
  float volume=GameAudio.volume(this,"music");music.volume(volume);if(premium!=null)premium.resumeGame();else if(volume>0)music.start();if(db!=null){pulse();listenInvites();}
 }
 @Override protected void onPause(){if(inbox!=null)inbox.stop();currentInvites=new ArrayList<>();presence.removeCallbacks(heartbeat);if(music!=null)music.stop();if(premium!=null)premium.pauseGame();super.onPause();}
 @Override protected void onDestroy(){if(inbox!=null)inbox.stop();detach();if(music!=null)music.stop();if(audio!=null)audio.close();super.onDestroy();}
 void watch(String id){
  detach();roomId=id;page="table";view=null;room=null;sendBusy=false;lastCallSeq=-1;lastTricks=-1;lastCallSeat=-1;callTime=0;lastPlayed=-1;dealShown=false;celebrated=false;
  if(!isGuest())getSharedPreferences("online",0).edit().putString(uid,id).apply();
  init();title("Tisch wird geladen …");
  reactionListener=table(id).collection("reactions").addSnapshotListener((snapshot,err)->{
   if(err!=null||snapshot==null||!id.equals(roomId))return;
   reactionValues.clear();reactionTimes.clear();
   for(DocumentSnapshot d:snapshot.getDocuments()){Long v=d.getLong("value");com.google.firebase.Timestamp at=d.getTimestamp("at");
    if(v!=null&&at!=null){reactionValues.put(d.getId(),v.intValue());reactionTimes.put(d.getId(),at.toDate().getTime());}}
   if(room!=null&&page.equals("table"))renderTable();
  });
  roomListener=table(id).addSnapshotListener((s,e)->{
   if(!page.equals("table")||!id.equals(roomId))return;
   if(e!=null){failure("Spieltisch lesen",e);return;}if(s==null)return;
   if(!s.exists()){if(!s.getMetadata().isFromCache()){forget();home();msg("Tisch nicht mehr vorhanden.");}return;}
   List<String> seats=seats(s);
   if(!seats.contains(uid)){forget();home();return;}
   room=s;host=uid.equals(s.getString("owner"));
   for(String p:seats)if(!p.isEmpty()&&!p.startsWith("bot:")&&!p.equals(uid)&&!guestListeners.containsKey(p)){
    ListenerRegistration l=table(id).collection("guests").document(p).addSnapshotListener((g,err)->{
     if(err!=null||g==null||!g.exists()||!page.equals("table")||!id.equals(roomId))return;
     Map<String,Object> data=new HashMap<>();data.put("name",g.getString("name")+" · GAST");data.put("character",KlaberCharacters.value(g.get("character"),null));profiles.put(p,data);renderTable();
    });guestListeners.put(p,l);
   }
   if("playing".equals(s.getString("status"))){
    if(viewListener==null)viewListener=table(id).collection("views").document(uid).addSnapshotListener((v,err)->{
     if(err!=null){error(err);return;}if(v!=null&&v.exists()){view=v.getData();sendBusy=false;renderTable();}
    });
    if(host)for(String player:seats){
     if(player.equals(uid)||commandListeners.containsKey(player))continue;
     ListenerRegistration listener=table(id).collection("commands").document(player)
       .addSnapshotListener(MetadataChanges.INCLUDE,(cmd,err)->{
        if(err!=null){msg("Spielzug-Abonnement: "+err.getMessage());return;}
        if(cmd!=null&&cmd.exists()&&!cmd.getMetadata().hasPendingWrites())process(id,player);
       });
     commandListeners.put(player,listener);
    }
   }
   renderTable();
  });
 }
 void forget(){getSharedPreferences("online",0).edit().remove(uid).apply();}
 static List<String> seats(DocumentSnapshot s){
  List<String> result=new ArrayList<>();Object raw=s.get("players");
  if(raw instanceof List)for(Object x:(List<?>)raw)if(x instanceof String)result.add((String)x);return result;
 }
 List<String> lobbyOrder(DocumentSnapshot s){
  List<String> order=new ArrayList<>();
  if(s.get("seatOrder") instanceof List)order.addAll((List<String>)s.get("seatOrder"));
  else order.addAll(seats(s));
  while(order.size()<4)order.add("");return order;
 }
 void moveSeat(int target){
  if(room==null)return;DocumentReference ref=table(roomId);
  db.runTransaction(tx->{DocumentSnapshot s=tx.get(ref);
   if(!"waiting".equals(s.getString("status"))||!seats(s).contains(uid))throw new IllegalStateException("Platzwechsel nicht möglich.");
   if(!(s.get("seatOrder") instanceof List))throw new IllegalStateException("Bitte einen neuen Tisch erstellen.");
   List<String> order=lobbyOrder(s);if(!order.get(target).isEmpty())throw new IllegalStateException("Platz bereits belegt.");
   int old=order.indexOf(uid);if(old<0)throw new IllegalStateException("Kein eigener Platz.");
   order.set(old,"");order.set(target,uid);tx.update(ref,"seatOrder",order);return null;
  }).addOnFailureListener(e->failure("Sitzplatz wechseln",e));
 }
 void avatar(LinearLayout row,String player,int seat){
  LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setGravity(17);
  row.addView(box,new LinearLayout.LayoutParams(0,-2,1));
  ImageView img=new ImageView(this);photo(img,"");box.addView(img,70,70);
  TextView t=new TextView(this);t.setTextColor(cream);t.setGravity(17);t.setTextSize(13);
  t.setText(player.startsWith("bot:")?"KI "+player.substring(4):player.equals(uid)?"Du":"Spieler");box.addView(t);
  if(player.startsWith("bot:"))return;
  Map<String,Object> cached=profiles.get(player);
  if(cached!=null){photo(img,(String)cached.get("photo"));t.setText(player.equals(uid)?"Du":(String)cached.get("name"));return;}
  db.collection("klaberProfiles").document(player).get().addOnSuccessListener(s->{
   if(!s.exists())return;profiles.put(player,s.getData());photo(img,s.getString("photo"));
   t.setText(player.equals(uid)?selfLabel():s.getString("name"));
  });
 }
 int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
 boolean biddingAnimation(){return view!=null&&Boolean.TRUE.equals(view.get("bidding"));}
 void renderTable(){
  if(!page.equals("table")||room==null)return;
  boolean playing="playing".equals(room.getString("status"));
  if(playing&&view!=null){renderPremium();return;}
  boolean fixed=playing&&view!=null&&!Boolean.TRUE.equals(view.get("ended"));
  if(fixed)gameInit();else init();
  if(!fixed)title(playing?"Magyar Kláber · Spiel":"Spieltisch");
  List<String> players=seats(room);
  if(playing&&view!=null&&view.get("seats") instanceof List)players=new ArrayList<>((List<String>)view.get("seats"));
  if(!playing){
   List<String> order=lobbyOrder(room);
   int my=Math.max(0,order.indexOf(uid));
   String[] labels=new String[4];for(int i=0;i<4;i++){String player=order.get((i+my)%4);labels[i]=player.isEmpty()?"Frei":player.equals(uid)?selfLabel():display(players,players.indexOf(player));}
   KlaberTableView preview=new KlaberTableView(this,Collections.emptyList(),0,labels);
   applyReactions(preview,order,my);
   column.addView(preview,new LinearLayout.LayoutParams(-1,KlaberTableView.preferredHeight(this)));
   for(int i=0;i<4;i++){final int index=i;String player=order.get((i+my)%4);
    if(player.isEmpty())continue;
    Map<String,Object> cached=profiles.get(player);
    if(player.equals(uid))preview.setSeat(i,selfLabel(),KlaberTableView.avatar(this,myCharacter));
    else if(cached!=null)preview.setSeat(i,String.valueOf(cached.get("name")),KlaberTableView.avatar(this,KlaberCharacters.value(cached.get("character"),cached.get("photo"))));
    else db.collection("klaberProfiles").document(player).get().addOnSuccessListener(s->{if(!s.exists())return;
     profiles.put(player,s.getData());preview.setSeat(index,s.getString("name"),KlaberTableView.avatar(this,KlaberCharacters.value(s.get("character"),s.get("photo"))));});
   }
   for(int i=0;i<4;i++){final int seat=i;String player=order.get(i);
    if(player.isEmpty())btn("Platz "+(i+1)+" · Frei · Platz wählen",()->moveSeat(seat));
    else{line("Platz "+(i+1)+" · "+(player.equals(uid)?"Du":display(players,players.indexOf(player))));
     if(player.equals(uid))line("Dein Platz · Partner gegenüber");}
   }
  }
  if(!playing){
   line(players.size()+" / 4 Spieler · Partner sitzen gegenüber");
   btn("😊 Reagieren",this::chooseReaction);
   if(isGuest())btn("Tischcharakter auswählen",()->KlaberCharacters.choose(this,myCharacter,i->{myCharacter=i;publishGuest(roomId,()->renderTable());}));
   if(isGuest())btn("Gastname ändern",()->{EditText f=new EditText(this);f.setText(guestName);f.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(24)});new AlertDialog.Builder(this).setTitle("Gastname ändern").setView(f).setNegativeButton("Abbrechen",null).setPositiveButton("Ändern",(d,w)->{String n=f.getText().toString().trim();if(n.length()<2){msg("Mindestens 2 Zeichen.");return;}guestName=n;publishGuest(roomId,()->renderTable());}).show();});
   if(host)line("Der Tischleiter muss während des Spiels in der Online-Ansicht bleiben.");
   line("Einladungscode: "+roomId);
   btn("Über WhatsApp einladen",()->share(roomId,null));
   if(host&&!isGuest())btn("Online-Spieler an diesen Tisch einladen",this::inviteToCurrentTable);
   if(host)btn("Spiel starten · freie Plätze mit KI",()->startGame(roomId));
   btn("Tisch verlassen",this::leave);
  }else if(view==null){line("Spielstand wird geladen …");}
  else{
   int bidder=num("bidder"),turn=num("turn"),my=players.indexOf(uid);
   String[] suits={"Eichel","Blatt","Schellen","Herz"};
   int tr=num("trump"),bid=num("bid");
   music.stage(Boolean.TRUE.equals(view.get("bidding"))?1:num("tricks")>=7?2:0);
   boolean bidding=Boolean.TRUE.equals(view.get("bidding"));
   if(fixed&&!bidding){
    List<?> scores=view.get("scores") instanceof List?(List<?>)view.get("scores"):Collections.emptyList();
    String a=scores.size()==2?String.valueOf(scores.get(my%2)):"0";
    String b=scores.size()==2?String.valueOf(scores.get(1-my%2)):"0";
    if(tr>=0){
     gameLine("Trumpf: "+suits[tr]+" · "+a+" : "+b);
     gameLine("Gewählt von: "+display(players,bidder));
     gameLine(turn==my?"Du bist am Zug":"Am Zug: "+display(players,turn));
     gameLine("Stich "+Math.min(8,num("tricks")+1)+"/8 · Spielwert ×"+(1<<Math.max(0,num("level"))));
     if(Boolean.TRUE.equals(view.get("canKontra")))gameButton(new String[]{"KONTRA","REKONTRA","SUBKONTRA","HIRSCHKONTRA"}[Math.min(3,Math.max(0,num("level")))],()->send("K",0));
    }else{
     gameLine("Reizen · "+(bid==0?"Noch kein Gebot":suits[bid-1]));
     gameLine("Am Zug: "+display(players,turn));
    }
   }else if(!fixed){
    line(tr<0?"Reizen · "+(bid==0?"Noch kein Gebot":suits[bid-1]):"Trumpf: "+suits[tr]);
    if(bidder>=0)line("Trumpf gereizt von: "+display(players,bidder));
    line(turn<0?"Runde beendet":"Am Zug: "+display(players,turn));
   }
   List<Card> tableCards=cards("table");
   String[] names=new String[4];for(int i=0;i<4;i++){
    String player=players.get((i+my+4)%4);
    names[i]=player.startsWith("bot:")?new String[]{"Du","KI 1","Partner","KI 2"}[i]:display(players,(i+my+4)%4);
   }
   int relativeLeader=(num("leader")-my+4)%4;
   KlaberTableView tableView=new KlaberTableView(this,tableCards,relativeLeader,names);
   applyReactions(tableView,players,my);
   if(tr>=0&&bidder>=0)tableView.setTrump((bidder-my+4)%4,Suit.values()[tr]);
   int seq=num("callSeq"),cs=num("callSeat");
   if(seq!=lastCallSeq&&cs>=0){lastCallSeq=seq;String call=String.valueOf(view.get("callText"));
    lastCallText=call;lastCallSeat=(cs-my+4)%4;callTime=android.os.SystemClock.uptimeMillis();audio.say(call);}
   long remain=2200-(android.os.SystemClock.uptimeMillis()-callTime);
   if(remain>0&&lastCallSeat>=0)tableView.setCall(lastCallSeat,lastCallText,remain);
   int tricks=num("tricks");
   if(lastTricks>tricks){celebrated=false;dealShown=false;lastPlayed=-1;}
   if(turn>=0)tableView.setActive((turn-my+4)%4);
   if(biddingAnimation()&&!dealShown){dealShown=true;tableView.animateDeal();}
   if(lastTricks>=0&&tricks>lastTricks&&num("winner")>=0){
    int prevLeader=(num("lastLeader")-my+4)%4;
    tableView.animateCollect(cards("lastTrick"),prevLeader,(num("winner")-my+4)%4,(num("winner")-my+4)%2==1);
   }else if(!tableCards.isEmpty()){
    int key=tricks*4+tableCards.size();if(key!=lastPlayed){tableView.animatePlay((relativeLeader+tableCards.size()-1)%4);lastPlayed=key;}
   }
   if(lastTricks>=0&&tricks>lastTricks&&num("winner")>=0&&(num("winner")-my+4)%2==1)audio.snap();
   lastTricks=tricks;
   if(fixed&&bidding)((KlaberGameLayout)column).addBidTable(tableView);
   else if(fixed)((KlaberGameLayout)column).addTable(tableView);
   else column.addView(tableView,new LinearLayout.LayoutParams(-1,KlaberTableView.preferredHeight(this)));
   for(int i=0;i<4;i++){final int seat=i;String player=players.get((i+my+4)%4);
    if(player.startsWith("bot:"))continue;
    Map<String,Object> cached=profiles.get(player);
    if(cached!=null){tableView.setSeat(seat,player.equals(uid)?selfLabel():String.valueOf(cached.get("name")),decode((String)cached.get("photo")));continue;}
    db.collection("klaberProfiles").document(player).get().addOnSuccessListener(s->{if(!s.exists())return;
     profiles.put(player,s.getData());tableView.setSeat(seat,player.equals(uid)?selfLabel():s.getString("name"),decode(s.getString("photo")));});
   }
   if(fixed)gameButton("😊 Reagieren",this::chooseReaction);
   else btn("😊 Reagieren",this::chooseReaction);
   if(view.get("history") instanceof List&&!((List<?>)view.get("history")).isEmpty()){
    if(fixed)gameButton("Stichübersicht",this::showHistory);else btn("Stichübersicht",this::showHistory);
   }
   if(fixed&&bidding){
    gameLine("Reizen · "+(bid>0?suits[bid-1]:"Noch kein Gebot")+(bidder>=0?" · "+display(players,bidder):""));
    String call=String.valueOf(view.get("callText"));
    gameLine(num("callSeq")<=0||cs<0?"Wer bietet zuerst?":display(players,cs)+": "+call);
    gameLine("Am Zug: "+(turn==my?"Du":display(players,turn)));
    if(view.get("bidHistory") instanceof List){
     List<?> bids=(List<?>)view.get("bidHistory");if(!bids.isEmpty()&&bids.get(bids.size()-1) instanceof Map){
      Map<?,?> last=(Map<?,?>)bids.get(bids.size()-1);int seat=((Number)last.get("seat")).intValue(),value=((Number)last.get("value")).intValue();
      gameLine("Letztes Gebot · "+display(players,seat)+" · "+(value==0?"Passe":suits[value-1]));
     }
    }
    ((KlaberGameLayout)column).addBidHand(new KlaberHandView(this,cards("hand"),Collections.emptyList(),null));
    if(turn==my){
     for(int i=bid+1;i<=4;i++){final int value=i;gameButton(i+" · "+suits[i-1],()->send("B",value));}
     gameButton("Passen",()->send("B",0));
    }
   }else if(fixed){
    List<Card> hand=cards("hand"),legal=cards("legal");
    if(!bidding&&Boolean.TRUE.equals(view.get("canMeld")))gameButton("Terz / Quart / Quint melden",()->send("D",0));
    if(!bidding&&Boolean.TRUE.equals(view.get("canBella")))gameButton("BELLA!",()->send("E",0));
    ((KlaberGameLayout)column).addHand(new KlaberHandView(this,hand,legal,bidding?null:c->send("P",OnlineGame.id(c))));

   }else{
    if(num("winner")>=0)line("Letzter Stich: "+display(players,num("winner")));
    if(Boolean.TRUE.equals(view.get("ended"))){
     if(!celebrated){celebrated=true;List<?> scores=view.get("scores") instanceof List?(List<?>)view.get("scores"):Collections.emptyList();
      String title="Runde beendet";if(scores.size()==2&&scores.get(0) instanceof Number&&scores.get(1) instanceof Number){
       int a=((Number)scores.get(0)).intValue(),b=((Number)scores.get(1)).intValue();title=a==b?"Unentschieden":(a>b)==(my%2==0)?"Dein Team gewinnt!":"Gegnerteam gewinnt!";
      }column.addView(new VictoryView(this,title),new LinearLayout.LayoutParams(-1,dp(150)));}
     line("Endstand: "+view.get("scores"));
     if(host)btn("Neue Runde",()->resetGame(roomId));
    }
   }
  }
  if(!fixed)  btn("Zum Online-Menü · Platz behalten",this::home);
 }
 String display(List<String> players,int p){
  if(p<0||p>=players.size())return "Unbekannt";
  String id=players.get(p);if(id.equals(uid))return isGuest()?guestName+" · GAST":"Du";if(id.startsWith("bot:"))return "KI "+id.substring(4);
  Map<String,Object> data=profiles.get(id);return data==null?"Spieler "+(p+1):String.valueOf(data.get("name"));
 }
 int num(String k){Object n=view.get(k);return n instanceof Number?((Number)n).intValue():-1;}
 List<Card> cards(String key){
  List<Card> out=new ArrayList<>();Object values=view.get(key);
  if(values instanceof List)for(Object x:(List<?>)values)if(x instanceof Number){
   int id=((Number)x).intValue();if(id>=0&&id<32)out.add(new Card(Suit.values()[id/8],Rank.values()[id%8]));
  }return out;
 }
 DocumentReference state(String id){return table(id).collection("private").document("state");}
 void publish(Transaction tx,String id,OnlineGame game,List<String> seats){
  for(int p=0;p<4;p++)if(!seats.get(p).startsWith("bot:")){
   Map<String,Object> v=game.view(p);v.put("seats",seats);
   tx.set(table(id).collection("views").document(seats.get(p)),v);
  }
 }
 OnlineGame replay(Map<String,Object> state){
  List<String> seats=(List<String>)state.get("seats");
  boolean[] bots=new boolean[4];for(int i=0;i<4;i++)bots[i]=seats.get(i).startsWith("bot:");
  OnlineGame g=new OnlineGame(((Number)state.get("seed")).longValue(),bots);g.automatic();
  List<String> events=(List<String>)state.get("events");
  for(String event:events){String[] parts=event.split("[|]");g.action(Integer.parseInt(parts[0]),parts[1],Integer.parseInt(parts[2]));g.automatic();}
  return g;
 }
 void startGame(String id){newGame(id,false);}
 void resetGame(String id){new AlertDialog.Builder(this).setMessage("Neue Runde starten?").setNegativeButton("Abbrechen",null).setPositiveButton("Starten",(d,w)->newGame(id,true)).show();}
 void newGame(String id,boolean reset){
  // Firestore numbers must also be exact JavaScript integers. Random uses only 48 bits.
  final long seed=new java.security.SecureRandom().nextLong()&((1L<<48)-1);
  db.runTransaction(tx->{
   DocumentSnapshot r=tx.get(table(id)),old=tx.get(state(id));
   if(!uid.equals(r.getString("owner")))throw new IllegalStateException("Nur der Tischleiter kann starten.");
   if(reset){if(!old.exists()||!replay(old.getData()).ended)throw new IllegalStateException("Runde läuft noch.");}
   else if(!"waiting".equals(r.getString("status")))throw new IllegalStateException("Bereits gestartet.");
   List<String> seats=lobbyOrder(r);for(int i=0;i<4;i++)if(seats.get(i).isEmpty())seats.set(i,"bot:"+i);
   boolean[] bots=new boolean[4];for(int i=0;i<4;i++)bots[i]=seats.get(i).startsWith("bot:");
   OnlineGame g=new OnlineGame(seed,bots);g.automatic();
   Map<String,Object> st=new HashMap<>();st.put("seed",seed);st.put("seats",seats);st.put("events",new ArrayList<String>());
   tx.set(state(id),st);if(!reset)tx.update(table(id),"status","playing");publish(tx,id,g,seats);return null;
  }).addOnSuccessListener(v->{if(!reset)clearSentInvites(id);}).addOnFailureListener(e->failure("Spiel starten",e));
 }
 void send(String kind,int value){
  if(sendBusy||roomId==null)return;
  sendBusy=true;
  if(host){sendAsHost(roomId,kind,value);return;}
  Map<String,Object> m=new HashMap<>();m.put("kind",kind);m.put("value",value);
  table(roomId).collection("commands").document(uid).set(m).addOnSuccessListener(v->{
   sendBusy=false;
  }).addOnFailureListener(e->{sendBusy=false;msg("Spielzug konnte nicht gesendet werden: "+e.getMessage());});
 }
 void sendAsHost(String id,String kind,int value){
  // The host can validate and publish its own move in one transaction.
  // Avoid a second write to the single-use command document.
  db.runTransaction(tx->{
   DocumentSnapshot r=tx.get(table(id)),st=tx.get(state(id));
   if(!r.exists()||!st.exists()||!uid.equals(r.getString("owner"))
      ||!"playing".equals(r.getString("status")))throw new IllegalStateException("Tisch nicht verfügbar.");
   Map<String,Object> data=st.getData();List<String> seats=(List<String>)data.get("seats");
   int p=seats.indexOf(uid);
   if(p<0)throw new IllegalStateException("Kein Platz am Tisch.");
   OnlineGame g=replay(data);g.action(p,kind,value);g.automatic();
   List<String> events=new ArrayList<>((List<String>)data.get("events"));
   events.add(p+"|"+kind+"|"+value);
   tx.update(state(id),"events",events);publish(tx,id,g,seats);return null;
  }).addOnSuccessListener(v->{sendBusy=false;}).addOnFailureListener(e->{
   sendBusy=false;msg("Spielzug des Tischleiters konnte nicht übernommen werden: "+e.getMessage());
  });
 }
 void process(String id,String player){
  DocumentReference command=table(id).collection("commands").document(player);
  db.runTransaction(tx->{
   DocumentSnapshot r=tx.get(table(id)),st=tx.get(state(id)),cmd=tx.get(command);
   if(!cmd.exists()||!st.exists()||!uid.equals(r.getString("owner")))return null;
   Map<String,Object> data=st.getData();List<String> seats=(List<String>)data.get("seats");
   int p=seats.indexOf(player);
   if(p<0||!seats(r).contains(player)){tx.delete(command);return null;}
   OnlineGame g=replay(data);String kind=cmd.getString("kind");Long val=cmd.getLong("value");
   try{
    if(kind==null||val==null||val<0||val>31)throw new IllegalArgumentException();
    g.action(p,kind,val.intValue());g.automatic();
   }catch(IllegalArgumentException|IllegalStateException ex){tx.delete(command);return null;}
   List<String> events=new ArrayList<>((List<String>)data.get("events"));
   events.add(p+"|"+kind+"|"+val);
   tx.update(state(id),"events",events);publish(tx,id,g,seats);tx.delete(command);return null;
  }).addOnFailureListener(e->failure("Spielzug verarbeiten",e));
 }
 void leave(){
  if(room==null)return;String id=roomId;
  if(host){new AlertDialog.Builder(this).setMessage("Tisch für alle schließen?").setNegativeButton("Abbrechen",null).setPositiveButton("Schließen",(d,w)->closeTable(id)).show();return;}
  db.runTransaction(tx->{DocumentSnapshot s=tx.get(table(id));
   if(!"waiting".equals(s.getString("status")))throw new IllegalStateException("Spiel läuft bereits.");
   List<String> players=seats(s);players.remove(uid);
   if(s.get("seatOrder") instanceof List){List<String> order=lobbyOrder(s);order.set(order.indexOf(uid),"");tx.update(table(id),"players",players,"seatOrder",order);}
   else tx.update(table(id),"players",players);return null;
  }).addOnSuccessListener(v->{if(isGuest())table(id).collection("guests").document(uid).delete();table(id).collection("reactions").document(uid).delete();forget();home();}).addOnFailureListener(this::error);
 }
 String selfLabel(){return isGuest()?guestName+" · GAST":"Du";}
 void clearSentInvites(String id){
  if(isGuest())return;
  db.collection("klaberInvites").whereEqualTo("from",uid).get(Source.SERVER).addOnSuccessListener(s->{
   for(DocumentSnapshot d:s.getDocuments())if(id.equals(d.getString("table"))){
    KlaberInvites.Entry t=new KlaberInvites.Entry(d);
    db.runTransaction(tx->{DocumentSnapshot latest=tx.get(t.ref);if(t.matches(latest))tx.delete(t.ref);return null;});
   }
  });
 }
 void closeTable(String id){
  // Remove private views and queued commands before deleting the parent.
  table(id).get().addOnSuccessListener(s->{
   WriteBatch batch=db.batch();for(String p:seats(s)){
    batch.delete(table(id).collection("views").document(p));batch.delete(table(id).collection("commands").document(p));batch.delete(table(id).collection("guests").document(p));batch.delete(table(id).collection("reactions").document(p));
   }batch.delete(state(id));batch.delete(table(id));
   batch.commit().addOnSuccessListener(v->{clearSentInvites(id);forget();home();}).addOnFailureListener(this::error);
  }).addOnFailureListener(this::error);
 }
 @Override public void onBackPressed(){if(page.equals("table")&&room!=null&&(host||"waiting".equals(room.getString("status")))){leave();return;}if(page.equals("home"))finish();else if(page.equals("friends")||page.equals("profile")||page.equals("online")||page.equals("invites"))home();else if(page.equals("friendlist"))friends();else home();}
}
