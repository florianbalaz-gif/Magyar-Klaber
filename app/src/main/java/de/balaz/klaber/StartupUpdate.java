package de.balaz.klaber;
import android.widget.Toast;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import org.json.*;
import java.net.*;
import java.io.*;
final class StartupUpdate {
 static final String REPO="florianbalaz-gif/Magyar-Klaber";
 static boolean mobileAllowed(Context a){return a.getSharedPreferences("updates",Context.MODE_PRIVATE).getBoolean("mobileAllowed",false);}
 static void check(Activity a,Runnable next){check(a,next,false);}
 static void check(Activity a,Runnable next,boolean manual){
  new Thread(()->{
   String url=null,version=null;boolean success=false;
   try{
    HttpURLConnection c=(HttpURLConnection)new URL("https://api.github.com/repos/"+REPO+"/releases/latest").openConnection();
    c.setConnectTimeout(3500);c.setReadTimeout(3500);c.setRequestProperty("Accept","application/vnd.github+json");
    try(InputStream in=c.getInputStream()){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
    JSONObject j=new JSONObject(out.toString("UTF-8"));String tag=j.getString("tag_name");
    int code=Integer.parseInt(tag.replaceFirst("^v",""));long installed=a.getPackageManager().getPackageInfo(a.getPackageName(),0).getLongVersionCode();
    if(code>installed){JSONArray assets=j.getJSONArray("assets");for(int i=0;i<assets.length();i++){JSONObject asset=assets.getJSONObject(i);String u=asset.getString("browser_download_url");if(asset.getString("name").equals("Magyar-Klaber.apk")&&u.startsWith("https://github.com/"+REPO+"/releases/download/")){url=u;version=tag;break;}}}
    success=true;}finally{c.disconnect();}
   }catch(Exception ignored){}
   final String download=url,tag=version;final boolean checked=success;
   a.runOnUiThread(()->{if(a.isFinishing()||a.isDestroyed())return;next.run();if(download!=null)new AlertDialog.Builder(a).setTitle("Update verfügbar").setMessage("Neue Version "+tag+" herunterladen?").setNegativeButton("Später",null).setPositiveButton("Download",(d,w)->start(a,download)).show();else if(manual)Toast.makeText(a,checked?"Version ist aktuell":"Updateprüfung fehlgeschlagen",Toast.LENGTH_LONG).show();});
  }).start();
 }
 static void start(Activity a,String url){
  try{
   DownloadManager dm=(DownloadManager)a.getSystemService(Context.DOWNLOAD_SERVICE);
   DownloadManager.Request r=new DownloadManager.Request(Uri.parse(url)).setTitle("Magyar Kláber Update").setMimeType("application/vnd.android.package-archive").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setAllowedOverMetered(mobileAllowed(a)).setAllowedOverRoaming(false);
   long id=dm.enqueue(r);
   ProgressDialog p=new ProgressDialog(a);p.setTitle("Update wird geladen");p.setMessage(mobileAllowed(a)?"Download über WLAN oder mobile Daten":"Warte auf WLAN / Download");p.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);p.setMax(100);p.setCancelable(true);p.show();
   Handler h=new Handler(Looper.getMainLooper());
   h.post(new Runnable(){public void run(){if(a.isDestroyed()||a.isFinishing())return;try(android.database.Cursor c=dm.query(new DownloadManager.Query().setFilterById(id))){if(c!=null&&c.moveToFirst()){int state=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));long total=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),done=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));if(total>0)p.setProgress((int)(100*done/total));if(state==DownloadManager.STATUS_SUCCESSFUL){p.dismiss();Uri uri=dm.getUriForDownloadedFile(id);Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);try{a.startActivity(intent);}catch(Exception e){Toast.makeText(a,"APK bitte über Downloads öffnen",Toast.LENGTH_LONG).show();}return;}if(state==DownloadManager.STATUS_FAILED){p.dismiss();Toast.makeText(a,"Download fehlgeschlagen",Toast.LENGTH_LONG).show();return;}}}catch(Exception e){p.dismiss();return;}h.postDelayed(this,500);}});
  }catch(Exception e){Toast.makeText(a,"Update konnte nicht geladen werden",Toast.LENGTH_LONG).show();}
 }
}
